# Firestore Security Specification (Phase 0)

## Data Invariants
1. **Identity Integrity**: Every user-owned document (`originForms`, `tokenRecords`, `patentRecords`, `ipArtifacts`) must have `ownerUid == request.auth.uid` on creation and `ownerUid` cannot change on update.
2. **PII Isolation**: Private emails live strictly in `/userPrivateProfiles/{userId}`, readable and writable only by the matching authenticated user (`userId == request.auth.uid`) or a verified admin.
3. **RBAC Enforcement**: Non-admin users cannot self-assign `role == 'admin'` or mutate `/admins/{userId}`. Only the verified bootstrapped admin (`genisisexodusleviticus@gmail.com`) or an existing admin in `/admins/{uid}` may promote admins, assign roles, or authorize/freeze tokens (`authorizationStatus`).
4. **Temporal & Schema Integrity**: Every write validates required + allowed keys (`hasAll` + `hasOnly`), string length bounds, hex SHA-256 patterns, and `request.time` server timestamps.
5. **Terminal State Protection**: Once an `originForms` document reaches `status == 'revoked'` or a `patentRecords` document reaches `filingStatus == 'granted'`, non-admin updates are blocked.

## Dirty Dozen Test Payloads (Expected: PERMISSION_DENIED)
1. **Unauthenticated read/write** to `/originForms/form-1` (`auth == null`).
2. **Unverified email write** (`auth.token.email_verified == false`) attempting to spoof admin email.
3. **Self-assigned Admin Role**: Non-admin user creating `/userRoles/{uid}` with `role: 'admin'`.
4. **Shadow Field Injection**: Creating `/tokenRecords/tok-1` with extra ghost field `isMasterVerified: true`.
5. **Identity Spoofing**: Creating `/originForms/form-2` with `ownerUid: 'other-uid'`.
6. **Document ID Poisoning**: Creating `/patentRecords/` with 300-character invalid ID containing spaces/symbols.
7. **Unbounded Array / List Attack**: Creating `/userRoles/{uid}` with 20 permission entries (exceeding `.size() <= 8`).
8. **Client Timestamp Forgery**: Creating `/originForms/form-3` with a backdated `createdAt` not matching `request.time`.
9. **Non-Admin Token Authorization**: Viewer/Curator attempting to update `authorizationStatus` on `/tokenRecords/tok-1` to `'authorized'`.
10. **Immutable Owner Tampering**: Updating `ownerUid` or `createdAt` on an existing `/ipArtifacts/{artifactId}`.
11. **Terminal State Bypass**: Non-admin attempting to edit a `'granted'` patent record in `/patentRecords/{patentId}`.
12. **PII Cross-User Scrape**: Non-admin user listing `/userPrivateProfiles` or reading another user's private profile.
