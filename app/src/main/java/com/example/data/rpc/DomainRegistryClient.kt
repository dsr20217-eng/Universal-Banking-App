package com.example.data.rpc

import com.example.core.EndpointConfiguration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class DomainWhoisRecord(
    val domain: String,
    val ldhName: String,
    val handle: String,
    val registrar: String,
    val statuses: List<String>,
    val registeredDate: String,
    val expirationDate: String,
    val lastChangedDate: String,
    val nameservers: List<String>,
    val dnssecSigned: Boolean,
    val rawRdapUrl: String,
    val queriedAtMillis: Long = System.currentTimeMillis()
)

data class AuthorityProbeResult(
    val id: String,
    val label: String,
    val url: String,
    val httpCode: Int,
    val isReachable: Boolean,
    val latencyMs: Long,
    val snippet: String
)

/**
 * Real-time public RDAP / WHOIS lookup and public authority/infrastructure HTTP probe client.
 */
class DomainRegistryClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun probeAuthorityAndGovEndpoints(): List<AuthorityProbeResult> = withContext(Dispatchers.IO) {
        val targets = listOf(
            Triple("icann", "ICANN Root Portal", "https://www.icann.org"),
            Triple("whois", "WHOIS Directory Portal", "https://www.whois.org"),
            Triple("cf_trace", "Cloudflare Edge Trace", "https://www.cloudflare.com/cdn-cgi/trace"),
            Triple("cf_doh_a", "Cloudflare DoH IPv4 (A)", "https://cloudflare-dns.com/dns-query?name=icann.org&type=A"),
            Triple("cf_doh_aaaa", "Cloudflare DoH IPv6 (AAAA)", "https://cloudflare-dns.com/dns-query?name=icann.org&type=AAAA"),
            Triple("sec_gov", "SEC EDGAR Public Portal", "https://www.sec.gov/robots.txt"),
            Triple("irs_gov", "IRS Public Information", "https://www.irs.gov"),
            Triple("treasury_api", "US Treasury Fiscal Data API", "https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v2/accounting/od/avg_interest_rates?page[size]=1"),
            Triple("fed_gov", "Federal Reserve Public Portal", "https://www.federalreserve.gov")
        )

        targets.map { (id, label, url) ->
            val start = System.currentTimeMillis()
            runCatching {
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("User-Agent", "CoreLens-Android/6.0 (contact@corelens.local)")
                    .get()
                if (url.contains("cloudflare-dns.com")) {
                    reqBuilder.header("Accept", "application/dns-json")
                } else {
                    reqBuilder.header("Accept", "application/json, text/plain, text/html")
                }
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    val latency = System.currentTimeMillis() - start
                    val body = resp.body?.string().orEmpty().replace("\n", " ").take(140)
                    AuthorityProbeResult(
                        id = id,
                        label = label,
                        url = url,
                        httpCode = resp.code,
                        isReachable = resp.isSuccessful || resp.code in 300..399 || resp.code == 403,
                        latencyMs = latency,
                        snippet = if (body.isNotBlank()) body else "HTTP ${resp.code} ${resp.message}"
                    )
                }
            }.getOrElse { err ->
                AuthorityProbeResult(
                    id = id,
                    label = label,
                    url = url,
                    httpCode = 0,
                    isReachable = false,
                    latencyMs = System.currentTimeMillis() - start,
                    snippet = err.message ?: "Unreachable"
                )
            }
        }
    }

    suspend fun lookupDomain(rawDomain: String): Result<DomainWhoisRecord> = withContext(Dispatchers.IO) {
        runCatching {
            val cleaned = rawDomain.trim()
                .lowercase()
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore("/")
                .substringBefore(":")
            require(cleaned.isNotBlank() && "." in cleaned && !cleaned.contains(" ")) {
                "Enter a valid domain name (e.g. bitcoin.org or example.com)"
            }

            val url = EndpointConfiguration.rdapDomainUrl(cleaned)
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Accept", "application/rdap+json, application/json")
                .header("User-Agent", "CoreLens-Android/6.0")
                .get()
            EndpointConfiguration.resolveEndpointHeaders(
                endpointUrl = url,
                includeMagicHeadersIfConfigured = true
            ).forEach { (k, v) -> reqBuilder.header(k, v) }
            val request = reqBuilder.build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.code == 404) {
                    throw IllegalStateException("No RDAP registration found for '$cleaned' (unregistered or unsupported TLD)")
                }
                if (!response.isSuccessful) {
                    throw IllegalStateException("RDAP HTTP ${response.code}: ${response.message}")
                }
                parseRdapJson(cleaned, url, JSONObject(body))
            }
        }
    }

    private fun parseRdapJson(queryDomain: String, sourceUrl: String, json: JSONObject): DomainWhoisRecord {
        val ldhName = json.optString("ldhName", queryDomain)
        val handle = json.optString("handle", "N/A")

        val statusesArr = json.optJSONArray("status")
        val statuses = buildList {
            if (statusesArr != null) {
                for (i in 0 until statusesArr.length()) {
                    val s = statusesArr.optString(i)
                    if (s.isNotBlank()) add(s)
                }
            }
        }

        var registered = "Unknown"
        var expiration = "Unknown"
        var lastChanged = "Unknown"
        val events = json.optJSONArray("events")
        if (events != null) {
            for (i in 0 until events.length()) {
                val ev = events.optJSONObject(i) ?: continue
                val action = ev.optString("eventAction").lowercase()
                val date = ev.optString("eventDate", "")
                when (action) {
                    "registration" -> registered = date
                    "expiration" -> expiration = date
                    "last changed", "last update of rdap database" -> if (lastChanged == "Unknown") lastChanged = date
                }
            }
        }

        val nameserversArr = json.optJSONArray("nameservers")
        val nameservers = buildList {
            if (nameserversArr != null) {
                for (i in 0 until nameserversArr.length()) {
                    val ns = nameserversArr.optJSONObject(i)?.optString("ldhName").orEmpty()
                    if (ns.isNotBlank()) add(ns)
                }
            }
        }

        var registrar = "Not disclosed"
        val entities = json.optJSONArray("entities")
        if (entities != null) {
            for (i in 0 until entities.length()) {
                val ent = entities.optJSONObject(i) ?: continue
                val roles = ent.optJSONArray("roles")
                var isRegistrar = false
                if (roles != null) {
                    for (r in 0 until roles.length()) {
                        if (roles.optString(r).equals("registrar", ignoreCase = true)) {
                            isRegistrar = true
                        }
                    }
                }
                if (isRegistrar) {
                    val vcard = ent.optJSONArray("vcardArray")?.optJSONArray(1)
                    if (vcard != null) {
                        for (v in 0 until vcard.length()) {
                            val entry = vcard.optJSONArray(v) ?: continue
                            if (entry.optString(0) == "fn") {
                                registrar = entry.optString(3, registrar)
                                break
                            }
                        }
                    }
                    if (registrar == "Not disclosed") {
                        registrar = ent.optString("handle", registrar)
                    }
                }
            }
        }

        val dnssecSigned = json.optJSONObject("secureDNS")?.optBoolean("delegationSigned", false) == true

        return DomainWhoisRecord(
            domain = queryDomain,
            ldhName = ldhName,
            handle = handle,
            registrar = registrar,
            statuses = statuses,
            registeredDate = registered,
            expirationDate = expiration,
            lastChangedDate = lastChanged,
            nameservers = nameservers,
            dnssecSigned = dnssecSigned,
            rawRdapUrl = sourceUrl
        )
    }
}
