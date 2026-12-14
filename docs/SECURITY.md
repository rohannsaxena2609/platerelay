# Security Model

## Authentication

The API acts as an OAuth2 resource server. Keycloak issues signed access tokens; the API validates tokens and maps realm roles to application authorities. Configure issuer and client settings through environment variables rather than source control.

## Authorization rules

- Donor write operations require the donor role and must bind the requested donor identity to the signed `donor_id` claim.
- Recipient claim and pickup operations require the recipient role and must bind the requested recipient identity to `recipient_id`.
- Administrative registration operations require the admin role.
- A role check alone is not an ownership check. Keep both checks in write paths.

## Secret handling

- Keep database passwords, OIDC client secrets, and AI provider keys out of Git.
- Use local environment files that are excluded by Git, and rotate credentials that may have been exposed.
- Do not log bearer tokens, API keys, or unredacted personal data.
- Keep optional AI intake disabled unless an operator intentionally configures it.

## AI intake boundary

AI output is an untrusted suggestion, not an authorization decision or a published donation. Validate structured fields, retain provenance, and require the owning donor to review and approve or reject the draft. Never infer allergen or dietary safety from generated text.

## Change review

For security-sensitive changes, review both role enforcement and resource ownership, add negative tests for cross-owner access, and verify that error responses do not expose secrets or internal implementation details.
