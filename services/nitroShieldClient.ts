import { ShieldEvolutionStage } from '../types';

export interface ShieldStageSpec {
    stage: ShieldEvolutionStage;
    name: string;
    subtitle: string;
    pdxCost: number;
    primaryColor: string;
    secondaryColor: string;
    energyWatts: string;
    cuteTrait: string;
    unlockedFeature: string;
}

export const SHIELD_EVOLUTION_STAGES: ShieldStageSpec[] = [
    {
        stage: 1,
        name: 'Spark Pip',
        subtitle: 'Hatchling Plasma Core',
        pdxCost: 0,
        primaryColor: '#00f3ff',
        secondaryColor: '#38bdf8',
        energyWatts: '1.2 GW Nitro',
        cuteTrait: 'Glowing cyan eyes & bouncy rounded hex carapace',
        unlockedFeature: 'Bubble Header Guard + Sparkle Payload Sieve'
    },
    {
        stage: 2,
        name: 'Prism Sprout',
        subtitle: 'Twin-Fin Crystal Guardian',
        pdxCost: 2500,
        primaryColor: '#10b981',
        secondaryColor: '#34d399',
        energyWatts: '4.8 GW Nitro',
        cuteTrait: 'Twin crystal ear-fins & emerald orbital halo',
        unlockedFeature: 'Nitro Burst Cushion (IP Rate-Limit Damper)'
    },
    {
        stage: 3,
        name: 'Nitro Kit',
        subtitle: 'Supersonic Cyber-Fox Spirit',
        pdxCost: 7500,
        primaryColor: '#c084fc',
        secondaryColor: '#f472b6',
        energyWatts: '14.5 GW Nitro',
        cuteTrait: 'Cyber-fox crest, rosy telemetry cheeks & twin thrusters',
        unlockedFeature: 'Starlight DNS Vault (Encrypted DoH & Safe-Link Guard)'
    },
    {
        stage: 4,
        name: 'Aegis Fox',
        subtitle: 'Winged Sovereign Bastion',
        pdxCost: 18000,
        primaryColor: '#f59e0b',
        secondaryColor: '#fbbf24',
        energyWatts: '42.0 GW Nitro',
        cuteTrait: 'Feathered energy wings, gold crown sigil & triple ring',
        unlockedFeature: 'Ghost Ribbon Cloak (Strict Origin Lock & No-Referrer)'
    },
    {
        stage: 5,
        name: 'Decillion Seraph',
        subtitle: 'Celestial Overdrive Matrix',
        pdxCost: 45000,
        primaryColor: '#f43f5e',
        secondaryColor: '#ffd700',
        energyWatts: '128.0 GW Nitro',
        cuteTrait: 'Quad seraphic nitro wings, sacred starlight crown & prism core',
        unlockedFeature: 'Full-Spectrum Autonomous Defense + Max Nitro Overdrive'
    }
];

export interface FirewallProbeResult {
    id: string;
    label: string;
    endpoint: string;
    httpStatus: number;
    outcome: 'BLOCKED' | 'THROTTLED' | 'ALLOWED' | 'ERROR';
    shieldHeader: string;
    detail: string;
    latencyMs: number;
}

export function syncClientShieldPolicy(enabled: boolean, originCloakActive: boolean): void {
    if (typeof document === 'undefined') return;
    const head = document.head;
    if (!head) return;

    let meta = head.querySelector('meta[name="referrer"]') as HTMLMetaElement | null;
    if (!meta) {
        meta = document.createElement('meta');
        meta.name = 'referrer';
        head.appendChild(meta);
    }
    meta.content = enabled && originCloakActive ? 'no-referrer' : 'strict-origin-when-cross-origin';
}

export function sanitizeOutboundUrl(rawUrl: string): string | null {
    try {
        const parsed = new URL(rawUrl, window.location.origin);
        if (parsed.protocol === 'https:' || parsed.protocol === 'http:') {
            return parsed.toString();
        }
        return null;
    } catch {
        return null;
    }
}

export async function runFirewallSelfTestProbes(
    apiBaseUrl: string,
    includeRateProbe: boolean
): Promise<FirewallProbeResult[]> {
    const probes: { id: string; label: string; url: string; headers?: Record<string, string> }[] = [
        {
            id: 'probe-header',
            label: 'Security Header & CSP Envelope Verification',
            url: `${apiBaseUrl}/api/health`
        },
        {
            id: 'probe-xss',
            label: 'Simulated XSS Vector (?probe=<script>alert(1)</script>)',
            url: `${apiBaseUrl}/api/health?probe=${encodeURIComponent('<script>alert(1)</script>')}`
        },
        {
            id: 'probe-sqli',
            label: "Simulated SQLi Vector (?probe=' OR 1=1--)",
            url: `${apiBaseUrl}/api/health?probe=${encodeURIComponent("' OR 1=1--")}`
        }
    ];

    if (includeRateProbe) {
        probes.push({
            id: 'probe-rate',
            label: 'Sliding-Window Burst Damper Test',
            url: `${apiBaseUrl}/api/health`,
            headers: { 'x-plexus-probe': 'rate-test' }
        });
    }

    const results: FirewallProbeResult[] = [];
    for (const p of probes) {
        const start = performance.now();
        try {
            const res = await fetch(p.url, { headers: p.headers });
            const latencyMs = Math.max(1, Math.round(performance.now() - start));
            const shieldHeader = res.headers.get('x-plexus-nitro-shield') || 'NONE';
            let detail = `HTTP ${res.status}`;
            try {
                const body = await res.json();
                detail = body.rule ? `${body.error} (${body.rule})` : `Status: ${body.status || 'ok'} · Height #${body.blockHeight || 1}`;
            } catch {
                // Plain text fallback
            }

            const outcome: FirewallProbeResult['outcome'] =
                res.status === 403 ? 'BLOCKED' : res.status === 429 ? 'THROTTLED' : 'ALLOWED';

            results.push({
                id: p.id,
                label: p.label,
                endpoint: p.url.replace(apiBaseUrl, ''),
                httpStatus: res.status,
                outcome,
                shieldHeader,
                detail,
                latencyMs
            });
        } catch (err) {
            results.push({
                id: p.id,
                label: p.label,
                endpoint: p.url.replace(apiBaseUrl, ''),
                httpStatus: 0,
                outcome: 'ERROR',
                shieldHeader: 'UNREACHABLE',
                detail: err instanceof Error ? err.message : 'Probe network failure',
                latencyMs: Math.max(1, Math.round(performance.now() - start))
            });
        }
    }

    return results;
}
