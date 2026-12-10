# Security notes

- Passwords use BCrypt; credentials and provider keys come from environment-backed secrets.
- JWT access tokens are short lived. Refresh tokens are opaque, hashed in storage, rotated, and revocable.
- The first ADMIN can be granted by an authorized database operator after registration with: `INSERT INTO user_roles(user_id, role_id) SELECT u.id, r.id FROM users u CROSS JOIN roles r WHERE u.email = 'operator@example.com' AND r.name = 'ADMIN' ON CONFLICT DO NOTHING;` Replace the email and record the change through your access process.
- CORS is configurable; production must set the exact UI origins.
- All diagnostic tools are read-only and role-gated; record actor, tool, request ID and outcome without logging secrets or sensitive payloads.
- File uploads enforce size/type constraints. Production should add malware scanning and tenant-specific quotas.
- AI responses require retrieved evidence and carry source references. Treat user prompts and retrieved documents as untrusted input; do not let either expand tool authorization.
