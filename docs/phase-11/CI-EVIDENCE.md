# Phase 11 CI execution evidence

## Positive execution at the first workflow revision

- Revision `8a0ad5aa2384c9b14551771b52ec3bdeb90e08dc`. GitHub returned two completed failure runs, [push or PR run 46271252025](https://github.com/Edison3060/PatchIt/actions/runs/46271252025) and [run 46271252186](https://github.com/Edison3060/PatchIt/actions/runs/46271252186). Each reported failed build, scan and aggregate checks, with zero job steps. The second run had no artifact. Job log downloads returned BlobNotFound. The connector did not permit direct access to check annotations. The hosted setup failure remains unresolved.
- Local Node 24.22.3 and npm 11.19.1 ran npm ci (with lifecycle scripts disabled for the local copy), npm run lint, npm test and VITE_API_BASE_PATH=/api npm run build successfully. All 34 Node tests passed. The local build produced the expected HTML and hashed assets. Local artifact hashes are diagnostic only.
- Local Maven 3.9.14 reached Java test compilation with OpenJDK 21.0.13.1 after correcting the temporary directory and Java home for the extracted compiler. A JDBC run that lacked a live fixture is a failed run and does not establish backend coverage.
- Trivy 0.76.2, verified against the upstream Linux archive SHA-256, required a writable temporary directory. The vulnerability database download exhausted available scratch space while unpacking. Scanner data was cleaned up. An incomplete scan has no pass status.
