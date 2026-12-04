import React, { useState, useMemo } from 'react';
import type { User } from 'firebase/auth';
import {
    FileCheck2,
    ShieldAlert,
    ShieldCheck,
    Award,
    Users,
    KeyRound,
    LogIn,
    LogOut,
    Search,
    Download,
    CheckCircle2,
    Lock,
    Sparkles,
    X,
    FileCode2
} from 'lucide-react';
import type {
    CustomToken,
    GovernanceRole,
    IpArtifactRecord,
    OriginFormRecord,
    PatentIpRecord,
    PermissionKey,
    TokenDatabaseRecord,
    UserRoleAssignment
} from '../types';
import {
    ALL_PERMISSIONS,
    ROLE_DEFAULT_PERMISSIONS,
    authorizeTokenRecord,
    mintCustomIpArtifact,
    submitOriginFormWithAutoPatent,
    updatePatentFilingStatus,
    updateTargetUserRoleAndPermissions
} from '../services/firebaseClient';

interface OriginIpGovernanceHubProps {
    firebaseUser: User | null;
    userRole: UserRoleAssignment | null;
    isAdmin: boolean;
    customTokens: CustomToken[];
    originForms: OriginFormRecord[];
    tokenRecords: TokenDatabaseRecord[];
    patentRecords: PatentIpRecord[];
    ipArtifacts: IpArtifactRecord[];
    allUserRoles: UserRoleAssignment[];
    onSignIn: () => Promise<void>;
    onSignOut: () => Promise<void>;
    onAddLog: (msg: string, type?: 'info' | 'success' | 'warning' | 'error') => void;
}

const OriginIpGovernanceHub: React.FC<OriginIpGovernanceHubProps> = ({
    firebaseUser,
    userRole,
    isAdmin,
    customTokens,
    originForms,
    tokenRecords,
    patentRecords,
    ipArtifacts,
    allUserRoles,
    onSignIn,
    onSignOut,
    onAddLog
}) => {
    const [subTab, setSubTab] = useState<'FORMS' | 'TOKENS' | 'PATENTS_IP' | 'ROLES'>('FORMS');
    const [statusBanner, setStatusBanner] = useState<{ text: string; ok: boolean } | null>(null);
    const [busy, setBusy] = useState(false);
    const [searchQuery, setSearchQuery] = useState('');
    const [categoryFilter, setCategoryFilter] = useState('ALL');
    const [popArtifact, setPopArtifact] = useState<IpArtifactRecord | PatentIpRecord | OriginFormRecord | null>(null);

    // Build combined selectable tokens list (custom forged tokens + core vault tokens)
    const selectableTokens = useMemo(() => {
        const core: {
            id: string;
            symbol: string;
            name: string;
            contractAddress: string;
            supply: number;
            unitValueUsd: number;
            mutationClass: TokenDatabaseRecord['mutationClass'];
        }[] = [
            {
                id: 'core-btc',
                symbol: 'BTC',
                name: 'Bitcoin Sovereign Reserve',
                contractAddress: '0x0000000000000000000000000000000000000btc',
                supply: 21000000,
                unitValueUsd: 61091,
                mutationClass: 'Sovereign'
            },
            {
                id: 'core-eth',
                symbol: 'ETH',
                name: 'Ethereum Mainnet Asset',
                contractAddress: '0x0000000000000000000000000000000000000eth',
                supply: 120000000,
                unitValueUsd: 1720.48,
                mutationClass: 'Quantum'
            },
            {
                id: 'core-pdx',
                symbol: 'PDX',
                name: 'Plexus Decillion Protocol Token',
                contractAddress: '0x4341decillion00000000000000000000000001',
                supply: 1000000000,
                unitValueUsd: 0.1506,
                mutationClass: 'Decillion'
            }
        ];

        const customMapped = customTokens.map((t) => ({
            id: t.id,
            symbol: t.symbol,
            name: t.name,
            contractAddress: t.contractAddress,
            supply: t.supply,
            unitValueUsd: t.unitValueUsd,
            mutationClass: t.mutationClass
        }));

        return [...customMapped, ...core];
    }, [customTokens]);

    // Origin Form State
    const [selectedTokenId, setSelectedTokenId] = useState<string>(selectableTokens[0]?.id || 'core-pdx');
    const [formTitle, setFormTitle] = useState('');
    const [formCategory, setFormCategory] = useState<OriginFormRecord['category']>('Token Genesis Origin');
    const [jurisdiction, setJurisdiction] = useState('United States · USPTO & Delaware Statutory Trust');
    const [inventorName, setInventorName] = useState(firebaseUser?.displayName || 'Keeper Michael');
    const [originNetwork, setOriginNetwork] = useState('Plexus Sovereign Mesh');
    const [ipClass, setIpClass] = useState<PatentIpRecord['ipClass']>('Cryptographic Protocol Patent');
    const [provenanceNotes, setProvenanceNotes] = useState('');

    // Manual IP Artifact Mint State
    const [artTitle, setArtTitle] = useState('');
    const [artType, setArtType] = useState<IpArtifactRecord['artifactType']>('Source Hash Proof');
    const [artPatentId, setArtPatentId] = useState(patentRecords[0]?.id || '');
    const [artEvidence, setArtEvidence] = useState('');

    const canWriteForms = isAdmin || Boolean(userRole?.permissions.includes('form:write'));
    const canAuthTokens = isAdmin || Boolean(userRole?.permissions.includes('token:auth'));
    const canCertifyIp = isAdmin || Boolean(userRole?.permissions.includes('ip:certify'));
    const canMintArtifacts = isAdmin || Boolean(userRole?.permissions.includes('artifact:mint'));
    const canManageRoles = isAdmin || Boolean(userRole?.permissions.includes('role:manage'));

    const filteredForms = useMemo(() => {
        const q = searchQuery.trim().toLowerCase();
        return originForms.filter((f) => {
            const matchCat = categoryFilter === 'ALL' || f.category === categoryFilter;
            const matchText =
                !q ||
                f.title.toLowerCase().includes(q) ||
                f.tokenSymbol.toLowerCase().includes(q) ||
                f.inventorName.toLowerCase().includes(q) ||
                f.originSha256.toLowerCase().includes(q);
            return matchCat && matchText;
        });
    }, [originForms, searchQuery, categoryFilter]);

    const handleSubmitOriginForm = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!firebaseUser) {
            setStatusBanner({ text: 'Sign in with Google first to save forms and patents.', ok: false });
            return;
        }
        const tok = selectableTokens.find((t) => t.id === selectedTokenId) || selectableTokens[0];
        if (!tok) return;

        setBusy(true);
        setStatusBanner(null);
        try {
            const result = await submitOriginFormWithAutoPatent({
                user: firebaseUser,
                isAdmin,
                title: formTitle.trim(),
                category: formCategory,
                tokenId: tok.id,
                tokenSymbol: tok.symbol,
                tokenName: tok.name,
                contractAddress: tok.contractAddress,
                supply: tok.supply,
                unitValueUsd: tok.unitValueUsd,
                mutationClass: tok.mutationClass,
                jurisdiction: jurisdiction.trim(),
                inventorName: inventorName.trim() || firebaseUser.displayName || 'Keeper',
                originNetwork: originNetwork.trim(),
                provenanceNotes: provenanceNotes.trim(),
                ipClass
            });

            setFormTitle('');
            setProvenanceNotes('');
            setStatusBanner({
                text: `Origin Form saved (${result.formId}), Token Record synced, Patent ${result.patentId} & Artifact ${result.artifactId} auto-recorded.`,
                ok: true
            });
            onAddLog(
                `ORIGIN & IP ARCHIVE :: Saved form [${result.formId}] + auto-added Patent [${result.patentId}] for ${tok.symbol}`,
                'success'
            );
        } catch (err) {
            const msg = err instanceof Error ? err.message : 'Failed to save Origin Form';
            setStatusBanner({ text: msg, ok: false });
            onAddLog(`ORIGIN FORM ERROR :: ${msg}`, 'error');
        } finally {
            setBusy(false);
        }
    };

    const handleAuthorizeToken = async (rec: TokenDatabaseRecord, nextStatus: 'authorized' | 'frozen' | 'pending') => {
        if (!firebaseUser) return;
        setBusy(true);
        setStatusBanner(null);
        try {
            await authorizeTokenRecord({ user: firebaseUser, tokenRecord: rec, nextStatus });
            setStatusBanner({
                text: `Token ${rec.symbol} status updated to ${nextStatus.toUpperCase()} with cryptographic Auth Seal artifact.`,
                ok: true
            });
            onAddLog(`TOKEN GOVERNANCE :: ${rec.symbol} set to ${nextStatus.toUpperCase()} by Admin`, 'success');
        } catch (err) {
            setStatusBanner({ text: err instanceof Error ? err.message : 'Token authorization failed', ok: false });
        } finally {
            setBusy(false);
        }
    };

    const handleUpgradePatent = async (patent: PatentIpRecord, nextStatus: PatentIpRecord['filingStatus']) => {
        setBusy(true);
        try {
            await updatePatentFilingStatus(patent.id, nextStatus);
            setStatusBanner({ text: `Patent ${patent.filingNumber} updated to ${nextStatus.toUpperCase()}.`, ok: true });
            onAddLog(`PATENT IP REGISTRY :: ${patent.filingNumber} -> ${nextStatus.toUpperCase()}`, 'success');
        } catch (err) {
            setStatusBanner({ text: err instanceof Error ? err.message : 'Patent update failed', ok: false });
        } finally {
            setBusy(false);
        }
    };

    const handleMintArtifact = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!firebaseUser) return;
        const targetPatent = patentRecords.find((p) => p.id === (artPatentId || patentRecords[0]?.id));
        if (!targetPatent) {
            setStatusBanner({ text: 'Submit an Origin Form first so a linked Patent Record exists.', ok: false });
            return;
        }
        setBusy(true);
        try {
            const artifactId = await mintCustomIpArtifact({
                user: firebaseUser,
                title: artTitle.trim(),
                artifactType: artType,
                patentId: targetPatent.id,
                tokenId: targetPatent.tokenId,
                tokenSymbol: targetPatent.tokenSymbol,
                evidencePayload: artEvidence.trim()
            });
            setArtTitle('');
            setArtEvidence('');
            setStatusBanner({ text: `IP Artifact ${artifactId} minted and sealed for ${targetPatent.tokenSymbol}.`, ok: true });
            onAddLog(`IP ARTIFACT MINTED :: ${artifactId} (${artType})`, 'success');
        } catch (err) {
            setStatusBanner({ text: err instanceof Error ? err.message : 'Artifact mint failed', ok: false });
        } finally {
            setBusy(false);
        }
    };

    const handleRoleChange = async (target: UserRoleAssignment, nextRole: GovernanceRole) => {
        if (!firebaseUser) return;
        setBusy(true);
        try {
            await updateTargetUserRoleAndPermissions({
                adminUser: firebaseUser,
                targetUid: target.uid,
                role: nextRole,
                permissions: ROLE_DEFAULT_PERMISSIONS[nextRole]
            });
            setStatusBanner({ text: `Updated ${target.displayName} role to ${nextRole.toUpperCase()}.`, ok: true });
            onAddLog(`RBAC GOVERNANCE :: ${target.displayName} assigned role [${nextRole}]`, 'success');
        } catch (err) {
            setStatusBanner({ text: err instanceof Error ? err.message : 'Role update failed', ok: false });
        } finally {
            setBusy(false);
        }
    };

    const handleTogglePermission = async (target: UserRoleAssignment, perm: PermissionKey) => {
        if (!firebaseUser) return;
        const has = target.permissions.includes(perm);
        const nextPerms = has ? target.permissions.filter((p) => p !== perm) : [...target.permissions, perm];
        setBusy(true);
        try {
            await updateTargetUserRoleAndPermissions({
                adminUser: firebaseUser,
                targetUid: target.uid,
                role: target.role,
                permissions: nextPerms
            });
            setStatusBanner({ text: `Permission ${perm} ${has ? 'revoked' : 'granted'} for ${target.displayName}.`, ok: true });
        } catch (err) {
            setStatusBanner({ text: err instanceof Error ? err.message : 'Permission update failed', ok: false });
        } finally {
            setBusy(false);
        }
    };

    const downloadJsonRecord = (filename: string, payload: unknown) => {
        const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json' });
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = filename;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        URL.revokeObjectURL(url);
    };

    return (
        <div className="h-full overflow-y-auto bg-[#020204] text-white p-5 space-y-5 scrollbar-thin scrollbar-thumb-[#333]">
            {/* Top Identity & RBAC Auth Header */}
            <div className="bg-[#08080c] border border-gold/30 rounded-lg p-4 flex flex-wrap items-center justify-between gap-4">
                <div>
                    <h2 className="font-mythic text-xl text-gold tracking-wider">
                        ORIGIN FORMS LIBRARY, TOKEN GOVERNANCE &amp; PATENT IP DATABASE
                    </h2>
                    <p className="text-xs text-dim mt-0.5">
                        Firestore-backed origin provenance forms, per-token authorization records, role-based admin access, auto-recorded patents, and IP artifacts.
                    </p>
                </div>

                {firebaseUser ? (
                    <div className="flex flex-wrap items-center gap-3">
                        <div className="text-right text-xs">
                            <div className="font-semibold text-white flex items-center justify-end gap-1.5">
                                {isAdmin ? <ShieldCheck className="w-3.5 h-3.5 text-resolve" /> : <KeyRound className="w-3.5 h-3.5 text-gold" />}
                                <span>{firebaseUser.displayName || firebaseUser.email}</span>
                            </div>
                            <div className="font-mono text-[11px] text-dim">
                                Role: <span className="text-gold uppercase">{userRole?.role || (isAdmin ? 'admin' : 'curator')}</span> ·{' '}
                                {userRole?.permissions.length || 0} permissions
                            </div>
                        </div>
                        <button
                            type="button"
                            onClick={onSignOut}
                            className="px-3 py-1.5 rounded border border-white/15 bg-[#0f1018] text-xs text-white hover:border-rage flex items-center gap-1.5"
                        >
                            <LogOut className="w-3.5 h-3.5 text-rage" />
                            Sign Out
                        </button>
                    </div>
                ) : (
                    <button
                        type="button"
                        onClick={onSignIn}
                        className="px-4 py-2 rounded bg-gold text-black text-xs font-semibold hover:bg-gold/90 flex items-center gap-2"
                    >
                        <LogIn className="w-4 h-4" />
                        Sign In with Google (Unlock DB &amp; Admin Auth)
                    </button>
                )}
            </div>

            {!firebaseUser && (
                <div className="bg-[#0b0c12] border border-triumph/40 rounded-lg p-4 text-xs text-white flex flex-wrap items-center justify-between gap-3">
                    <div className="flex items-center gap-2.5">
                        <ShieldAlert className="w-4 h-4 text-triumph shrink-0" />
                        <span>
                            Database access is protected by Firestore Security Rules and RBAC. Sign in with your Google account to save Origin Forms, authorize tokens, and record patents.
                        </span>
                    </div>
                    <button
                        type="button"
                        onClick={onSignIn}
                        className="px-3.5 py-1.5 rounded bg-resolve text-black font-semibold hover:bg-resolve/90"
                    >
                        Connect Google Identity
                    </button>
                </div>
            )}

            {statusBanner && (
                <div
                    className={`px-4 py-2.5 rounded border text-xs font-mono flex items-center justify-between ${
                        statusBanner.ok
                            ? 'bg-resolve/10 border-resolve/40 text-resolve'
                            : 'bg-rage/10 border-rage/40 text-rage'
                    }`}
                >
                    <span>{statusBanner.text}</span>
                    <button onClick={() => setStatusBanner(null)} className="text-dim hover:text-white">
                        <X className="w-3.5 h-3.5" />
                    </button>
                </div>
            )}

            {/* Sub-Tab Bar */}
            <div className="flex flex-wrap gap-2">
                {[
                    { id: 'FORMS', label: `Origin Forms Library (${originForms.length})`, icon: FileCheck2 },
                    { id: 'TOKENS', label: `Token Records & Admin Auth (${tokenRecords.length})`, icon: Lock },
                    { id: 'PATENTS_IP', label: `Patents & IP Artifacts (${patentRecords.length} / ${ipArtifacts.length})`, icon: Award },
                    { id: 'ROLES', label: `Permissions, Roles & Admin (${allUserRoles.length})`, icon: Users }
                ].map((t) => {
                    const Icon = t.icon;
                    const active = subTab === t.id;
                    return (
                        <button
                            key={t.id}
                            type="button"
                            onClick={() => setSubTab(t.id as typeof subTab)}
                            className={`px-3.5 py-2 rounded text-xs font-semibold border flex items-center gap-2 transition-colors ${
                                active
                                    ? 'bg-gold text-black border-gold'
                                    : 'bg-[#0a0a0f] text-dim border-white/10 hover:text-white'
                            }`}
                        >
                            <Icon className="w-3.5 h-3.5" />
                            {t.label}
                        </button>
                    );
                })}
            </div>

            {/* TAB 1: ORIGIN FORMS & LIBRARY */}
            {subTab === 'FORMS' && (
                <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
                    <form
                        onSubmit={handleSubmitOriginForm}
                        className="xl:col-span-5 bg-[#08080c] border border-gold/20 rounded-lg p-4 space-y-3.5"
                    >
                        <div className="flex items-center justify-between border-b border-white/10 pb-2">
                            <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                                <Sparkles className="w-4 h-4 text-gold" />
                                New Origin Provenance Form
                            </h3>
                            <span className="text-[11px] font-mono text-resolve">Auto-Adds Patent + IP Artifact</span>
                        </div>

                        <div>
                            <label className="block text-[11px] text-dim mb-1">Target Token Record</label>
                            <select
                                value={selectedTokenId}
                                onChange={(e) => setSelectedTokenId(e.target.value)}
                                className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs font-mono text-white"
                            >
                                {selectableTokens.map((t) => (
                                    <option key={t.id} value={t.id}>
                                        {t.symbol} — {t.name}
                                    </option>
                                ))}
                            </select>
                        </div>

                        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                            <div>
                                <label className="block text-[11px] text-dim mb-1">Origin Form Title</label>
                                <input
                                    type="text"
                                    required
                                    placeholder="Genesis Mint Assignment #1"
                                    value={formTitle}
                                    onChange={(e) => setFormTitle(e.target.value)}
                                    className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs text-white focus:border-gold focus:outline-none"
                                />
                            </div>
                            <div>
                                <label className="block text-[11px] text-dim mb-1">Form Category</label>
                                <select
                                    value={formCategory}
                                    onChange={(e) => setFormCategory(e.target.value as OriginFormRecord['category'])}
                                    className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs text-white"
                                >
                                    <option value="Token Genesis Origin">Token Genesis Origin</option>
                                    <option value="Cross-Rail Issuance">Cross-Rail Issuance</option>
                                    <option value="Custody Assignment">Custody Assignment</option>
                                    <option value="DNS Sovereign Anchor">DNS Sovereign Anchor</option>
                                </select>
                            </div>
                        </div>

                        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                            <div>
                                <label className="block text-[11px] text-dim mb-1">Inventor / Originator</label>
                                <input
                                    type="text"
                                    required
                                    value={inventorName}
                                    onChange={(e) => setInventorName(e.target.value)}
                                    className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs text-white focus:border-gold focus:outline-none"
                                />
                            </div>
                            <div>
                                <label className="block text-[11px] text-dim mb-1">Origin Network</label>
                                <input
                                    type="text"
                                    required
                                    value={originNetwork}
                                    onChange={(e) => setOriginNetwork(e.target.value)}
                                    className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs text-white focus:border-gold focus:outline-none"
                                />
                            </div>
                        </div>

                        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                            <div>
                                <label className="block text-[11px] text-dim mb-1">Legal Jurisdiction</label>
                                <input
                                    type="text"
                                    required
                                    value={jurisdiction}
                                    onChange={(e) => setJurisdiction(e.target.value)}
                                    className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs text-white focus:border-gold focus:outline-none"
                                />
                            </div>
                            <div>
                                <label className="block text-[11px] text-dim mb-1">Auto-Patent IP Class</label>
                                <select
                                    value={ipClass}
                                    onChange={(e) => setIpClass(e.target.value as PatentIpRecord['ipClass'])}
                                    className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs text-white"
                                >
                                    <option value="Cryptographic Protocol Patent">Cryptographic Protocol Patent</option>
                                    <option value="Utility Patent">Utility Patent</option>
                                    <option value="Token Design & Trademark">Token Design &amp; Trademark</option>
                                    <option value="Trade Secret Artifact">Trade Secret Artifact</option>
                                </select>
                            </div>
                        </div>

                        <div>
                            <label className="block text-[11px] text-dim mb-1">Technical Provenance &amp; IP Claims</label>
                            <textarea
                                rows={3}
                                required
                                minLength={6}
                                placeholder="Describe cryptographic issuance, chamber parameters, and patentable claims..."
                                value={provenanceNotes}
                                onChange={(e) => setProvenanceNotes(e.target.value)}
                                className="w-full bg-[#030305] border border-white/15 rounded p-2.5 text-xs text-white focus:border-gold focus:outline-none"
                            />
                        </div>

                        <button
                            type="submit"
                            disabled={busy || !firebaseUser || !canWriteForms}
                            className="w-full py-2.5 bg-gold text-black font-semibold text-xs rounded hover:bg-gold/90 disabled:opacity-40 transition-colors"
                        >
                            {busy ? 'Committing Origin Form & Auto-Patent...' : 'Save Origin Form to Library (+Auto Patent & IP Artifact)'}
                        </button>
                    </form>

                    {/* Saved Forms Library */}
                    <div className="xl:col-span-7 bg-[#08080c] border border-white/15 rounded-lg p-4 space-y-3">
                        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/10 pb-2.5">
                            <h3 className="text-sm font-semibold text-white">Origin Forms Library</h3>
                            <div className="flex flex-wrap gap-2">
                                <div className="flex items-center bg-[#030305] border border-white/15 rounded px-2.5 py-1">
                                    <Search className="w-3.5 h-3.5 text-dim mr-1.5" />
                                    <input
                                        type="text"
                                        placeholder="Search token, title, SHA-256..."
                                        value={searchQuery}
                                        onChange={(e) => setSearchQuery(e.target.value)}
                                        className="bg-transparent text-xs text-white focus:outline-none w-44"
                                    />
                                </div>
                                <select
                                    value={categoryFilter}
                                    onChange={(e) => setCategoryFilter(e.target.value)}
                                    className="bg-[#030305] border border-white/15 rounded px-2 py-1 text-xs text-white"
                                >
                                    <option value="ALL">All Categories</option>
                                    <option value="Token Genesis Origin">Token Genesis Origin</option>
                                    <option value="Cross-Rail Issuance">Cross-Rail Issuance</option>
                                    <option value="Custody Assignment">Custody Assignment</option>
                                    <option value="DNS Sovereign Anchor">DNS Sovereign Anchor</option>
                                </select>
                            </div>
                        </div>

                        {filteredForms.length === 0 ? (
                            <div className="text-xs text-dim py-10 text-center">
                                {firebaseUser
                                    ? 'No origin forms saved yet. Submit the form on the left to record a token origin and auto-generate its Patent & IP Artifact.'
                                    : 'Sign in with Google above to view and manage your Origin Forms Library.'}
                            </div>
                        ) : (
                            <div className="space-y-2.5 max-h-[500px] overflow-y-auto">
                                {filteredForms.map((form) => (
                                    <div key={form.id} className="bg-[#040407] border border-white/10 rounded p-3.5 space-y-1.5">
                                        <div className="flex flex-wrap items-center justify-between gap-2">
                                            <div className="flex items-center gap-2">
                                                <span className="font-mono text-xs px-2 py-0.5 rounded bg-gold/15 text-gold border border-gold/30">
                                                    {form.tokenSymbol}
                                                </span>
                                                <span className="text-sm font-semibold text-white">{form.title}</span>
                                            </div>
                                            <span className="text-[11px] font-mono text-resolve">{form.category}</span>
                                        </div>
                                        <p className="text-xs text-dim">{form.provenanceNotes}</p>
                                        <div className="flex flex-wrap items-center justify-between gap-2 text-[11px] font-mono text-dim pt-1">
                                            <span>
                                                Inventor: {form.inventorName} · {form.jurisdiction} · Auto-Patent: {form.autoPatentId}
                                            </span>
                                            <div className="flex gap-2">
                                                <button
                                                    type="button"
                                                    onClick={() => setPopArtifact(form)}
                                                    className="text-gold hover:underline"
                                                >
                                                    Inspect
                                                </button>
                                                <button
                                                    type="button"
                                                    onClick={() => downloadJsonRecord(`${form.id}.json`, form)}
                                                    className="text-resolve hover:underline"
                                                >
                                                    Export
                                                </button>
                                            </div>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        )}
                    </div>
                </div>
            )}

            {/* TAB 2: TOKEN RECORDS DATABASE & ADMIN AUTHORIZATION */}
            {subTab === 'TOKENS' && (
                <div className="bg-[#08080c] border border-white/15 rounded-lg p-4 space-y-4">
                    <div className="flex flex-wrap items-center justify-between gap-2 border-b border-white/10 pb-3">
                        <div>
                            <h3 className="text-sm font-semibold text-white">
                                Token Database Records &amp; Admin Authorization Console
                            </h3>
                            <p className="text-[11px] text-dim">
                                Admin or token:auth permission required to authorize or freeze token records and issue Token Auth Seal artifacts.
                            </p>
                        </div>
                        <span className={`text-xs font-mono ${canAuthTokens ? 'text-resolve' : 'text-triumph'}`}>
                            {canAuthTokens ? 'ADMIN TOKEN AUTH ENABLED' : 'READ / OWNER MODE (NEED token:auth)'}
                        </span>
                    </div>

                    {tokenRecords.length === 0 ? (
                        <div className="text-xs text-dim py-10 text-center">
                            No persistent token records yet. Submit an Origin Form or forge a token while signed in to initialize token records.
                        </div>
                    ) : (
                        <div className="grid grid-cols-1 lg:grid-cols-2 gap-3.5">
                            {tokenRecords.map((rec) => (
                                <div key={rec.id} className="bg-[#040407] border border-white/10 rounded p-4 space-y-2.5">
                                    <div className="flex items-start justify-between gap-3">
                                        <div>
                                            <div className="flex items-center gap-2">
                                                <span className="text-base font-bold text-white">{rec.name}</span>
                                                <span className="font-mono text-xs text-gold">{rec.symbol}</span>
                                                <span className="font-mono text-[11px] text-dim">{rec.mutationClass}</span>
                                            </div>
                                            <div className="text-[11px] font-mono text-dim mt-0.5 break-all">
                                                {rec.contractAddress}
                                            </div>
                                        </div>
                                        <span
                                            className={`font-mono text-xs font-semibold uppercase ${
                                                rec.authorizationStatus === 'authorized'
                                                    ? 'text-resolve'
                                                    : rec.authorizationStatus === 'frozen'
                                                        ? 'text-rage'
                                                        : 'text-triumph'
                                            }`}
                                        >
                                            {rec.authorizationStatus}
                                        </span>
                                    </div>

                                    <div className="grid grid-cols-3 gap-2 text-xs font-mono bg-black/40 p-2.5 rounded border border-white/5">
                                        <div>
                                            <div className="text-[10px] text-dim">Supply</div>
                                            <div className="tabular-nums text-white">{rec.supply.toLocaleString()}</div>
                                        </div>
                                        <div>
                                            <div className="text-[10px] text-dim">Unit Value</div>
                                            <div className="tabular-nums text-gold">${rec.unitValueUsd.toFixed(4)}</div>
                                        </div>
                                        <div>
                                            <div className="text-[10px] text-dim">Authorized By</div>
                                            <div className="truncate text-white">{rec.authorizedByName || 'Pending'}</div>
                                        </div>
                                    </div>

                                    <div className="flex flex-wrap items-center justify-between gap-2 text-[11px] font-mono text-dim">
                                        <span>Origin: {rec.latestOriginFormId || '-'} · Patent: {rec.latestPatentId || '-'}</span>
                                        {canAuthTokens && (
                                            <div className="flex gap-2">
                                                <button
                                                    type="button"
                                                    disabled={busy}
                                                    onClick={() => handleAuthorizeToken(rec, 'authorized')}
                                                    className="px-2.5 py-1 rounded bg-resolve text-black font-semibold hover:bg-resolve/90"
                                                >
                                                    Authorize
                                                </button>
                                                <button
                                                    type="button"
                                                    disabled={busy}
                                                    onClick={() => handleAuthorizeToken(rec, 'frozen')}
                                                    className="px-2.5 py-1 rounded bg-rage/20 border border-rage/50 text-rage hover:bg-rage/30"
                                                >
                                                    Freeze
                                                </button>
                                            </div>
                                        )}
                                    </div>
                                </div>
                            ))}
                        </div>
                    )}
                </div>
            )}

            {/* TAB 3: AUTO-ADDED PATENT RECORDS & IP ARTIFACTS */}
            {subTab === 'PATENTS_IP' && (
                <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
                    {/* Auto-Recorded Patent Registry */}
                    <div className="xl:col-span-7 bg-[#08080c] border border-white/15 rounded-lg p-4 space-y-3">
                        <div className="flex items-center justify-between border-b border-white/10 pb-2">
                            <h3 className="text-sm font-semibold text-white">
                                Auto-Added Patent &amp; Intellectual Property Records ({patentRecords.length})
                            </h3>
                            <span className="text-[11px] font-mono text-resolve">Cryptographic Priority Archive</span>
                        </div>

                        {patentRecords.length === 0 ? (
                            <div className="text-xs text-dim py-8 text-center">
                                Patent records are automatically recorded whenever an Origin Form or Token is created.
                            </div>
                        ) : (
                            <div className="space-y-2.5 max-h-[520px] overflow-y-auto">
                                {patentRecords.map((pat) => (
                                    <div key={pat.id} className="bg-[#040407] border border-white/10 rounded p-3.5 space-y-1.5">
                                        <div className="flex flex-wrap items-center justify-between gap-2">
                                            <div className="flex items-center gap-2">
                                                <span className="font-mono text-xs text-gold font-semibold">{pat.filingNumber}</span>
                                                <span className="text-sm font-semibold text-white">{pat.title}</span>
                                            </div>
                                            <span className="font-mono text-xs uppercase text-resolve">{pat.filingStatus}</span>
                                        </div>
                                        <p className="text-xs text-dim">{pat.claimSummary}</p>
                                        <div className="flex flex-wrap items-center justify-between gap-2 text-[11px] font-mono text-dim pt-1">
                                            <span>
                                                {pat.ipClass} · Token {pat.tokenSymbol} · SHA-256 {pat.contentSha256.slice(0, 14)}...
                                            </span>
                                            <div className="flex gap-2">
                                                {canCertifyIp && pat.filingStatus !== 'granted' && (
                                                    <button
                                                        type="button"
                                                        disabled={busy}
                                                        onClick={() =>
                                                            handleUpgradePatent(
                                                                pat,
                                                                pat.filingStatus === 'auto-recorded' ? 'examining' : 'granted'
                                                            )
                                                        }
                                                        className="px-2.5 py-0.5 rounded bg-gold text-black font-semibold"
                                                    >
                                                        {pat.filingStatus === 'auto-recorded' ? 'Move to Examining' : 'Grant IP Patent'}
                                                    </button>
                                                )}
                                                <button
                                                    type="button"
                                                    onClick={() => setPopArtifact(pat)}
                                                    className="text-gold hover:underline"
                                                >
                                                    Inspect
                                                </button>
                                            </div>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        )}
                    </div>

                    {/* IP Artifacts Mint & Certificates */}
                    <div className="xl:col-span-5 space-y-4">
                        <form
                            onSubmit={handleMintArtifact}
                            className="bg-[#08080c] border border-gold/20 rounded-lg p-4 space-y-3"
                        >
                            <h3 className="text-sm font-semibold text-white border-b border-white/10 pb-2 flex items-center gap-2">
                                <FileCode2 className="w-4 h-4 text-gold" />
                                Mint Additional IP Artifact Certificate
                            </h3>

                            <div>
                                <label className="block text-[11px] text-dim mb-1">Linked Patent Record</label>
                                <select
                                    value={artPatentId || patentRecords[0]?.id || ''}
                                    onChange={(e) => setArtPatentId(e.target.value)}
                                    className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs font-mono text-white"
                                >
                                    {patentRecords.map((p) => (
                                        <option key={p.id} value={p.id}>
                                            {p.filingNumber} ({p.tokenSymbol})
                                        </option>
                                    ))}
                                </select>
                            </div>

                            <div className="grid grid-cols-2 gap-2.5">
                                <div>
                                    <label className="block text-[11px] text-dim mb-1">Artifact Title</label>
                                    <input
                                        type="text"
                                        required
                                        placeholder="Cryptographic Claim Seal"
                                        value={artTitle}
                                        onChange={(e) => setArtTitle(e.target.value)}
                                        className="w-full bg-[#030305] border border-white/15 rounded px-2.5 py-1.5 text-xs text-white"
                                    />
                                </div>
                                <div>
                                    <label className="block text-[11px] text-dim mb-1">Artifact Type</label>
                                    <select
                                        value={artType}
                                        onChange={(e) => setArtType(e.target.value as IpArtifactRecord['artifactType'])}
                                        className="w-full bg-[#030305] border border-white/15 rounded px-2.5 py-1.5 text-xs text-white"
                                    >
                                        <option value="Source Hash Proof">Source Hash Proof</option>
                                        <option value="Origin Deed">Origin Deed</option>
                                        <option value="Patent Filing Certificate">Patent Filing Certificate</option>
                                        <option value="Token Auth Seal">Token Auth Seal</option>
                                    </select>
                                </div>
                            </div>

                            <div>
                                <label className="block text-[11px] text-dim mb-1">Evidence Payload (Hashed to SHA-256)</label>
                                <textarea
                                    rows={2}
                                    required
                                    value={artEvidence}
                                    onChange={(e) => setArtEvidence(e.target.value)}
                                    placeholder="Paste specification hash, repository commit, or notarized claim text..."
                                    className="w-full bg-[#030305] border border-white/15 rounded p-2 text-xs font-mono text-white"
                                />
                            </div>

                            <button
                                type="submit"
                                disabled={busy || !firebaseUser || !canMintArtifacts || patentRecords.length === 0}
                                className="w-full py-2 bg-resolve text-black font-semibold text-xs rounded hover:bg-resolve/90 disabled:opacity-40"
                            >
                                Mint &amp; Seal IP Artifact
                            </button>
                        </form>

                        <div className="bg-[#08080c] border border-white/15 rounded-lg p-4 space-y-2.5">
                            <h3 className="text-sm font-semibold text-white">Sealed IP Artifacts ({ipArtifacts.length})</h3>
                            <div className="space-y-2 max-h-64 overflow-y-auto">
                                {ipArtifacts.map((art) => (
                                    <div key={art.id} className="bg-[#040407] border border-white/10 rounded p-2.5 text-xs space-y-1">
                                        <div className="flex justify-between gap-2">
                                            <span className="font-semibold text-white truncate">{art.title}</span>
                                            <span className="font-mono text-[11px] text-gold shrink-0">{art.tokenSymbol}</span>
                                        </div>
                                        <div className="font-mono text-[10px] text-dim break-all">
                                            {art.artifactType} · SHA-256: {art.artifactHash.slice(0, 22)}...
                                        </div>
                                        <div className="flex gap-3 text-[11px] pt-0.5">
                                            <button
                                                type="button"
                                                onClick={() => setPopArtifact(art)}
                                                className="text-gold hover:underline"
                                            >
                                                Pop-Box Certificate
                                            </button>
                                            <button
                                                type="button"
                                                onClick={() => downloadJsonRecord(`${art.id}-certificate.json`, art)}
                                                className="text-resolve hover:underline flex items-center gap-1"
                                            >
                                                <Download className="w-3 h-3" />
                                                Download
                                            </button>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        </div>
                    </div>
                </div>
            )}

            {/* TAB 4: PERMISSIONS, ROLES & ADMIN AUTH */}
            {subTab === 'ROLES' && (
                <div className="bg-[#08080c] border border-white/15 rounded-lg p-4 space-y-4">
                    <div className="flex flex-wrap items-center justify-between gap-2 border-b border-white/10 pb-3">
                        <div>
                            <h3 className="text-sm font-semibold text-white">
                                Role-Based Access Control (RBAC), Permissions &amp; Admin Management
                            </h3>
                            <p className="text-[11px] text-dim">
                                Admins control role tiers (`admin`, `curator`, `auditor`, `viewer`) and granular token/IP permissions backed by Firestore Security Rules.
                            </p>
                        </div>
                        <span className={`text-xs font-mono ${canManageRoles ? 'text-resolve' : 'text-dim'}`}>
                            {canManageRoles ? 'ROLE MANAGER ACTIVE' : 'VIEWING ASSIGNED PERMISSIONS'}
                        </span>
                    </div>

                    {allUserRoles.length === 0 ? (
                        <div className="text-xs text-dim py-8 text-center">
                            Sign in with Google to initialize and inspect user roles &amp; permissions.
                        </div>
                    ) : (
                        <div className="space-y-3">
                            {allUserRoles.map((u) => (
                                <div key={u.uid} className="bg-[#040407] border border-white/10 rounded p-3.5 space-y-3">
                                    <div className="flex flex-wrap items-center justify-between gap-3">
                                        <div>
                                            <div className="text-sm font-semibold text-white flex items-center gap-2">
                                                <span>{u.displayName}</span>
                                                <span className="font-mono text-xs text-gold uppercase">[{u.role}]</span>
                                            </div>
                                            <div className="text-[11px] font-mono text-dim">UID: {u.uid}</div>
                                        </div>

                                        {canManageRoles && (
                                            <select
                                                value={u.role}
                                                disabled={busy}
                                                onChange={(e) => handleRoleChange(u, e.target.value as GovernanceRole)}
                                                className="bg-[#0a0a0f] border border-gold/30 rounded px-2.5 py-1 text-xs font-mono text-white"
                                            >
                                                <option value="admin">admin (Full Token Auth &amp; Roles)</option>
                                                <option value="curator">curator (Forms, Tokens, Artifacts)</option>
                                                <option value="auditor">auditor (IP Certification)</option>
                                                <option value="viewer">viewer (Read Only)</option>
                                            </select>
                                        )}
                                    </div>

                                    <div className="flex flex-wrap gap-2">
                                        {ALL_PERMISSIONS.map((perm) => {
                                            const active = u.permissions.includes(perm);
                                            return (
                                                <button
                                                    key={perm}
                                                    type="button"
                                                    disabled={!canManageRoles || busy}
                                                    onClick={() => handleTogglePermission(u, perm)}
                                                    className={`px-2.5 py-1 rounded border text-[11px] font-mono flex items-center gap-1.5 transition-colors ${
                                                        active
                                                            ? 'bg-resolve/15 border-resolve/40 text-resolve'
                                                            : 'bg-[#08080c] border-white/10 text-dim'
                                                    } ${canManageRoles ? 'hover:border-gold cursor-pointer' : 'cursor-default'}`}
                                                >
                                                    {active && <CheckCircle2 className="w-3 h-3" />}
                                                    {perm}
                                                </button>
                                            );
                                        })}
                                    </div>
                                </div>
                            ))}
                        </div>
                    )}
                </div>
            )}

            {/* Pop-Box Inspector Modal */}
            {popArtifact && (
                <div className="fixed inset-0 z-50 bg-black/85 backdrop-blur-sm flex items-center justify-center p-4">
                    <div className="bg-[#09090e] border border-gold/40 rounded-lg max-w-2xl w-full max-h-[85vh] flex flex-col shadow-2xl">
                        <div className="flex items-center justify-between px-4 py-3 border-b border-white/10">
                            <span className="font-mythic text-sm text-gold">IP ARTIFACT &amp; PATENT CERTIFICATE POP-BOX</span>
                            <button onClick={() => setPopArtifact(null)} className="text-dim hover:text-white">
                                <X className="w-4 h-4" />
                            </button>
                        </div>
                        <pre className="p-4 text-xs font-mono text-resolve overflow-auto flex-1 bg-black/50">
                            {JSON.stringify(popArtifact, null, 2)}
                        </pre>
                    </div>
                </div>
            )}
        </div>
    );
};

export default OriginIpGovernanceHub;
