# Public Release Checklist

This repository should remain private until every security item below is complete.

## Completed in the Working Tree

- Database password removed from application defaults.
- `.env` files ignored and `.env.example` added.
- Remote MCP HTTP binding guarded by Bearer token or explicit insecure-demo opt-in.
- Docker Compose added for MySQL, REST API, and optional MCP HTTP.
- Maven Wrapper, CI, JaCoCo reporting, MIT license, contributing guide, and security policy added.
- README and MCP documentation updated for public readers.

## Required Before Changing Visibility

- Rotate the previously committed database password anywhere it was reused.
- Finish and commit the portfolio-readiness changes.
- Rewrite Git history to remove the previously committed password from every commit.
- Force-push the rewritten private repository.
- Verify the removed value is absent from all branches and tags.
- Run a secret scanner against the rewritten repository.
- Verify CI passes on the rewritten `main` branch.
- Review GitHub repository description, topics, social preview, and pinned repositories.
- Change repository visibility to public only after all checks pass.

## History Rewrite Impact

The logical commit sequence, messages, authors, and dates can remain, but every rewritten commit receives a new hash. Existing clones must be replaced or carefully realigned after the force-push.
