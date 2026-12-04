import { initializeApp } from 'firebase/app';
import {
    getAuth,
    GoogleAuthProvider,
    signInWithPopup,
    signOut,
    onAuthStateChanged,
    User
} from 'firebase/auth';
import {
    getFirestore,
    doc,
    getDoc,
    getDocFromServer,
    setDoc,
    updateDoc,
    deleteDoc,
    collection,
    query,
    where,
    onSnapshot,
    writeBatch,
    serverTimestamp,
    Unsubscribe
} from 'firebase/firestore';
import firebaseConfig from '../firebase-applet-config.json';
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

export const BOOTSTRAPPED_ADMIN_EMAIL = 'genisisexodusleviticus@gmail.com';

export const ALL_PERMISSIONS: PermissionKey[] = [
    'token:create',
    'token:auth',
    'form:write',
    'ip:certify',
    'role:manage',
    'artifact:mint'
];

export const ROLE_DEFAULT_PERMISSIONS: Record<GovernanceRole, PermissionKey[]> = {
    admin: ALL_PERMISSIONS,
    curator: ['token:create', 'form:write', 'artifact:mint'],
    auditor: ['ip:certify'],
    viewer: []
};

const app = initializeApp(firebaseConfig);
export const db = getFirestore(app, firebaseConfig.firestoreDatabaseId);
export const auth = getAuth(app);

export enum OperationType {
    CREATE = 'create',
    UPDATE = 'update',
    DELETE = 'delete',
    LIST = 'list',
    GET = 'get',
    WRITE = 'write'
}

export interface FirestoreErrorInfo {
    error: string;
    operationType: OperationType;
    path: string | null;
    authInfo: {
        userId?: string | null;
        email?: string | null;
        emailVerified?: boolean | null;
        isAnonymous?: boolean | null;
        tenantId?: string | null;
        providerInfo?: {
            providerId?: string | null;
            email?: string | null;
        }[];
    };
}

export function handleFirestoreError(error: unknown, operationType: OperationType, path: string | null): never {
    const errInfo: FirestoreErrorInfo = {
        error: error instanceof Error ? error.message : String(error),
        authInfo: {
            userId: auth.currentUser?.uid,
            email: auth.currentUser?.email,
            emailVerified: auth.currentUser?.emailVerified,
            isAnonymous: auth.currentUser?.isAnonymous,
            tenantId: auth.currentUser?.tenantId,
            providerInfo:
                auth.currentUser?.providerData?.map((provider) => ({
                    providerId: provider.providerId,
                    email: provider.email
                })) || []
        },
        operationType,
        path
    };
    console.error('Firestore Error: ', JSON.stringify(errInfo));
    throw new Error(JSON.stringify(errInfo));
}

async function testConnection() {
    try {
        await getDocFromServer(doc(db, 'test', 'connection'));
    } catch (error) {
        if (error instanceof Error && error.message.includes('the client is offline')) {
            console.error('Please check your Firebase configuration.');
        }
    }
}
testConnection();

export function sanitizeDocId(raw: string): string {
    const cleaned = raw.replace(/[^a-zA-Z0-9_-]/g, '-').slice(0, 100);
    return cleaned || `id-${Date.now()}`;
}

export async function sha256Hex(input: string): Promise<string> {
    const buf = await window.crypto.subtle.digest('SHA-256', new TextEncoder().encode(input));
    return Array.from(new Uint8Array(buf))
        .map((b) => b.toString(16).padStart(2, '0'))
        .join('');
}

export function isBootstrappedAdminUser(user: User | null): boolean {
    return Boolean(user && user.emailVerified && user.email?.toLowerCase() === BOOTSTRAPPED_ADMIN_EMAIL);
}

export function subscribeAuth(callback: (user: User | null) => void): Unsubscribe {
    return onAuthStateChanged(auth, callback);
}

export async function signInWithGooglePopup(): Promise<User> {
    const provider = new GoogleAuthProvider();
    provider.setCustomParameters({ prompt: 'select_account' });
    const cred = await signInWithPopup(auth, provider);
    return cred.user;
}

export async function signOutFirebase(): Promise<void> {
    await signOut(auth);
}

export async function ensureUserGovernanceBootstrap(user: User): Promise<{
    roleDoc: UserRoleAssignment;
    isAdmin: boolean;
}> {
    if (!user.emailVerified) {
        throw new Error('Verified Google account email is required for database operations.');
    }

    const uid = sanitizeDocId(user.uid);
    const displayName = (user.displayName || user.email?.split('@')[0] || 'Keeper').slice(0, 80);
    const isBootstrapAdmin = isBootstrappedAdminUser(user);

    // 1. PII-isolated profile
    const privatePath = `userPrivateProfiles/${uid}`;
    try {
        const privateRef = doc(db, 'userPrivateProfiles', uid);
        const privateSnap = await getDoc(privateRef);
        if (!privateSnap.exists()) {
            await setDoc(privateRef, {
                uid,
                email: (user.email || 'unknown@plexus.local').slice(0, 200),
                createdAt: serverTimestamp()
            });
        }
    } catch (err) {
        handleFirestoreError(err, OperationType.WRITE, privatePath);
    }

    // 2. If bootstrapped admin email, ensure /admins/{uid} doc exists
    if (isBootstrapAdmin) {
        const adminPath = `admins/${uid}`;
        try {
            const adminRef = doc(db, 'admins', uid);
            const adminSnap = await getDoc(adminRef);
            if (!adminSnap.exists()) {
                await setDoc(adminRef, {
                    uid,
                    grantedBy: 'SYSTEM_BOOTSTRAP',
                    createdAt: serverTimestamp()
                });
            }
        } catch (err) {
            handleFirestoreError(err, OperationType.WRITE, adminPath);
        }
    }

    // 3. Ensure /userRoles/{uid} exists
    const rolePath = `userRoles/${uid}`;
    try {
        const roleRef = doc(db, 'userRoles', uid);
        const roleSnap = await getDoc(roleRef);
        if (!roleSnap.exists()) {
            const initialRole: GovernanceRole = isBootstrapAdmin ? 'admin' : 'curator';
            const initialPermissions = ROLE_DEFAULT_PERMISSIONS[initialRole];
            await setDoc(roleRef, {
                uid,
                displayName,
                role: initialRole,
                permissions: initialPermissions,
                updatedBy: uid,
                createdAt: serverTimestamp(),
                updatedAt: serverTimestamp()
            });
            return {
                roleDoc: {
                    uid,
                    displayName,
                    role: initialRole,
                    permissions: initialPermissions,
                    updatedBy: uid,
                    createdAt: new Date().toISOString(),
                    updatedAt: new Date().toISOString()
                },
                isAdmin: isBootstrapAdmin
            };
        }
        const data = roleSnap.data() as UserRoleAssignment;
        let hasAdminDoc = isBootstrapAdmin;
        if (!hasAdminDoc) {
            try {
                const adminSnap = await getDoc(doc(db, 'admins', uid));
                hasAdminDoc = adminSnap.exists();
            } catch {
                hasAdminDoc = false;
            }
        }
        return {
            roleDoc: data,
            isAdmin: hasAdminDoc || data.role === 'admin'
        };
    } catch (err) {
        handleFirestoreError(err, OperationType.WRITE, rolePath);
    }
}

export function subscribeGovernanceCollections(
    user: User,
    isAdminScope: boolean,
    handlers: {
        onForms: (items: OriginFormRecord[]) => void;
        onTokenRecords: (items: TokenDatabaseRecord[]) => void;
        onPatents: (items: PatentIpRecord[]) => void;
        onArtifacts: (items: IpArtifactRecord[]) => void;
        onRoles: (items: UserRoleAssignment[]) => void;
        onError: (err: Error) => void;
    }
): () => void {
    const uid = sanitizeDocId(user.uid);
    const unsubs: Unsubscribe[] = [];

    const listen = <T>(
        colName: string,
        ownerField: 'ownerUid' | 'uid',
        cb: (items: T[]) => void
    ) => {
        const colRef = collection(db, colName);
        const q = isAdminScope ? query(colRef) : query(colRef, where(ownerField, '==', uid));
        const unsub = onSnapshot(
            q,
            (snap) => {
                const rows = snap.docs.map((d) => d.data() as T);
                cb(rows);
            },
            (error) => {
                try {
                    handleFirestoreError(error, OperationType.LIST, colName);
                } catch (wrapped) {
                    handlers.onError(wrapped instanceof Error ? wrapped : new Error(String(wrapped)));
                }
            }
        );
        unsubs.push(unsub);
    };

    listen<OriginFormRecord>('originForms', 'ownerUid', handlers.onForms);
    listen<TokenDatabaseRecord>('tokenRecords', 'ownerUid', handlers.onTokenRecords);
    listen<PatentIpRecord>('patentRecords', 'ownerUid', handlers.onPatents);
    listen<IpArtifactRecord>('ipArtifacts', 'ownerUid', handlers.onArtifacts);
    listen<UserRoleAssignment>('userRoles', 'uid', handlers.onRoles);

    return () => {
        unsubs.forEach((u) => u());
    };
}

export async function submitOriginFormWithAutoPatent(params: {
    user: User;
    isAdmin: boolean;
    title: string;
    category: OriginFormRecord['category'];
    tokenId: string;
    tokenSymbol: string;
    tokenName: string;
    contractAddress: string;
    supply: number;
    unitValueUsd: number;
    mutationClass: TokenDatabaseRecord['mutationClass'];
    jurisdiction: string;
    inventorName: string;
    originNetwork: string;
    provenanceNotes: string;
    ipClass: PatentIpRecord['ipClass'];
}): Promise<{ formId: string; patentId: string; artifactId: string; sha256: string }> {
    const uid = sanitizeDocId(params.user.uid);
    const tokenDocId = sanitizeDocId(params.tokenId);
    const stamp = Date.now().toString(36);
    const formId = sanitizeDocId(`form-${params.tokenSymbol}-${stamp}`);
    const patentId = sanitizeDocId(`pat-${params.tokenSymbol}-${stamp}`);
    const artifactId = sanitizeDocId(`art-${params.tokenSymbol}-${stamp}`);

    const digestInput = `${formId}|${tokenDocId}|${params.tokenSymbol}|${params.title}|${params.inventorName}|${params.jurisdiction}|${params.provenanceNotes}`;
    const sha256 = await sha256Hex(digestInput);
    const filingNumber = `US-PLX-2026-${sha256.slice(0, 6).toUpperCase()}`;

    const batch = writeBatch(db);

    // 1. Origin Form
    batch.set(doc(db, 'originForms', formId), {
        id: formId,
        title: params.title.trim().slice(0, 120),
        category: params.category,
        tokenId: tokenDocId,
        tokenSymbol: params.tokenSymbol.toUpperCase().slice(0, 16),
        jurisdiction: params.jurisdiction.trim().slice(0, 80),
        inventorName: params.inventorName.trim().slice(0, 80),
        originNetwork: params.originNetwork.trim().slice(0, 80),
        provenanceNotes: params.provenanceNotes.trim().slice(0, 1500),
        originSha256: sha256,
        status: 'submitted',
        autoPatentId: patentId,
        ownerUid: uid,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
    });

    // 2. Token Database Record (create or update)
    const tokenRef = doc(db, 'tokenRecords', tokenDocId);
    const existingTokSnap = await getDoc(tokenRef);
    if (!existingTokSnap.exists()) {
        batch.set(tokenRef, {
            id: tokenDocId,
            symbol: params.tokenSymbol.toUpperCase().slice(0, 16),
            name: params.tokenName.slice(0, 80),
            contractAddress: params.contractAddress.slice(0, 128),
            supply: Math.max(1, Number(params.supply) || 1),
            unitValueUsd: Math.max(0.0001, Number(params.unitValueUsd) || 1),
            mutationClass: params.mutationClass,
            authorizationStatus: params.isAdmin ? 'authorized' : 'pending',
            authorizedByUid: params.isAdmin ? uid : '',
            authorizedByName: params.isAdmin ? (params.user.displayName || 'Admin').slice(0, 80) : '',
            latestOriginFormId: formId,
            latestPatentId: patentId,
            ownerUid: uid,
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp()
        });
    } else {
        batch.update(tokenRef, {
            latestOriginFormId: formId,
            latestPatentId: patentId,
            unitValueUsd: Math.max(0.0001, Number(params.unitValueUsd) || 1),
            mutationClass: params.mutationClass,
            updatedAt: serverTimestamp()
        });
    }

    // 3. Auto-Added Patent & Intellectual Property Record
    batch.set(doc(db, 'patentRecords', patentId), {
        id: patentId,
        filingNumber,
        title: `${params.tokenSymbol.toUpperCase()} — ${params.title.trim()}`.slice(0, 160),
        ipClass: params.ipClass,
        claimSummary: `Auto-recorded sovereign intellectual property claim covering ${params.tokenName} (${params.tokenSymbol.toUpperCase()}) on ${params.originNetwork} under ${params.jurisdiction}. ${params.provenanceNotes.trim()}`.slice(0, 2000),
        inventorName: params.inventorName.trim().slice(0, 80),
        tokenId: tokenDocId,
        tokenSymbol: params.tokenSymbol.toUpperCase().slice(0, 16),
        originFormId: formId,
        filingStatus: 'auto-recorded',
        contentSha256: sha256,
        ownerUid: uid,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
    });

    // 4. Auto-Minted IP Artifact Certificate
    batch.set(doc(db, 'ipArtifacts', artifactId), {
        id: artifactId,
        title: `Origin & Patent Deed: ${params.tokenSymbol.toUpperCase()} (${filingNumber})`.slice(0, 140),
        artifactType: 'Patent Filing Certificate',
        patentId,
        tokenId: tokenDocId,
        tokenSymbol: params.tokenSymbol.toUpperCase().slice(0, 16),
        artifactHash: sha256,
        metadata: {
            filingNumber,
            jurisdiction: params.jurisdiction.slice(0, 80),
            network: params.originNetwork.slice(0, 80),
            inventor: params.inventorName.slice(0, 80),
            autoRecorded: true
        },
        ownerUid: uid,
        createdAt: serverTimestamp()
    });

    try {
        await batch.commit();
        return { formId, patentId, artifactId, sha256 };
    } catch (err) {
        handleFirestoreError(err, OperationType.WRITE, `originForms/${formId}`);
    }
}

export async function autoRecordTokenAndPatentOnCreate(user: User, isAdmin: boolean, token: CustomToken): Promise<void> {
    if (!user.emailVerified) return;
    await submitOriginFormWithAutoPatent({
        user,
        isAdmin,
        title: `${token.name} Genesis Origin Record`,
        category: 'Token Genesis Origin',
        tokenId: token.id,
        tokenSymbol: token.symbol,
        tokenName: token.name,
        contractAddress: token.contractAddress,
        supply: token.supply,
        unitValueUsd: token.unitValueUsd,
        mutationClass: token.mutationClass,
        jurisdiction: 'Global Open-Web / USPTO Priority',
        inventorName: (user.displayName || 'Keeper').slice(0, 80),
        originNetwork: 'Plexus Sovereign Mesh',
        provenanceNotes: `Automated genesis provenance capture for ${token.symbol} (${token.contractAddress}) with attributes TPS=${token.attributes.throughputTps}, Stability=${token.attributes.stabilityIndex}%.`,
        ipClass: 'Cryptographic Protocol Patent'
    });
}

export async function authorizeTokenRecord(params: {
    user: User;
    tokenRecord: TokenDatabaseRecord;
    nextStatus: 'authorized' | 'frozen' | 'pending';
}): Promise<void> {
    const uid = sanitizeDocId(params.user.uid);
    const adminName = (params.user.displayName || params.user.email || 'Admin').slice(0, 80);
    const sealId = sanitizeDocId(`seal-${params.tokenRecord.symbol}-${Date.now().toString(36)}`);
    const sealHash = await sha256Hex(`${params.tokenRecord.id}|${params.nextStatus}|${uid}|${Date.now()}`);

    const batch = writeBatch(db);
    batch.update(doc(db, 'tokenRecords', params.tokenRecord.id), {
        authorizationStatus: params.nextStatus,
        authorizedByUid: uid,
        authorizedByName: adminName,
        updatedAt: serverTimestamp()
    });

    if (params.tokenRecord.latestPatentId) {
        batch.set(doc(db, 'ipArtifacts', sealId), {
            id: sealId,
            title: `Admin Token Auth Seal: ${params.tokenRecord.symbol} [${params.nextStatus.toUpperCase()}]`.slice(0, 140),
            artifactType: 'Token Auth Seal',
            patentId: sanitizeDocId(params.tokenRecord.latestPatentId),
            tokenId: params.tokenRecord.id,
            tokenSymbol: params.tokenRecord.symbol,
            artifactHash: sealHash,
            metadata: {
                status: params.nextStatus,
                authorizedBy: adminName,
                contractAddress: params.tokenRecord.contractAddress
            },
            ownerUid: uid,
            createdAt: serverTimestamp()
        });
    }

    try {
        await batch.commit();
    } catch (err) {
        handleFirestoreError(err, OperationType.UPDATE, `tokenRecords/${params.tokenRecord.id}`);
    }
}

export async function updatePatentFilingStatus(
    patentId: string,
    nextStatus: PatentIpRecord['filingStatus']
): Promise<void> {
    const path = `patentRecords/${patentId}`;
    try {
        await updateDoc(doc(db, 'patentRecords', patentId), {
            filingStatus: nextStatus,
            updatedAt: serverTimestamp()
        });
    } catch (err) {
        handleFirestoreError(err, OperationType.UPDATE, path);
    }
}

export async function mintCustomIpArtifact(params: {
    user: User;
    title: string;
    artifactType: IpArtifactRecord['artifactType'];
    patentId: string;
    tokenId: string;
    tokenSymbol: string;
    evidencePayload: string;
}): Promise<string> {
    const uid = sanitizeDocId(params.user.uid);
    const artifactId = sanitizeDocId(`art-${params.tokenSymbol}-${Date.now().toString(36)}`);
    const artifactHash = await sha256Hex(`${artifactId}|${params.patentId}|${params.evidencePayload}`);
    const path = `ipArtifacts/${artifactId}`;

    try {
        await setDoc(doc(db, 'ipArtifacts', artifactId), {
            id: artifactId,
            title: params.title.trim().slice(0, 140),
            artifactType: params.artifactType,
            patentId: sanitizeDocId(params.patentId),
            tokenId: sanitizeDocId(params.tokenId),
            tokenSymbol: params.tokenSymbol.toUpperCase().slice(0, 16),
            artifactHash,
            metadata: {
                evidenceDigest: artifactHash.slice(0, 24),
                certifiedBy: (params.user.displayName || 'Keeper').slice(0, 80),
                verified: true
            },
            ownerUid: uid,
            createdAt: serverTimestamp()
        });
        return artifactId;
    } catch (err) {
        handleFirestoreError(err, OperationType.CREATE, path);
    }
}

export async function updateTargetUserRoleAndPermissions(params: {
    adminUser: User;
    targetUid: string;
    role: GovernanceRole;
    permissions: PermissionKey[];
}): Promise<void> {
    const adminUid = sanitizeDocId(params.adminUser.uid);
    const targetId = sanitizeDocId(params.targetUid);
    const safePerms = params.permissions.filter((p) => ALL_PERMISSIONS.includes(p)).slice(0, 8);
    const rolePath = `userRoles/${targetId}`;

    try {
        await updateDoc(doc(db, 'userRoles', targetId), {
            role: params.role,
            permissions: safePerms,
            updatedBy: adminUid,
            updatedAt: serverTimestamp()
        });

        const adminDocRef = doc(db, 'admins', targetId);
        const existingAdmin = await getDoc(adminDocRef);
        if (params.role === 'admin' && !existingAdmin.exists()) {
            await setDoc(adminDocRef, {
                uid: targetId,
                grantedBy: adminUid,
                createdAt: serverTimestamp()
            });
        } else if (params.role !== 'admin' && existingAdmin.exists() && targetId !== adminUid) {
            await deleteDoc(adminDocRef);
        }
    } catch (err) {
        handleFirestoreError(err, OperationType.UPDATE, rolePath);
    }
}
