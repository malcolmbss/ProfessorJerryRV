# Facebook images

Save every new or edited Facebook image in `S:\Repositories\ProfessorJerryRV\Facebook`.

For tall Facebook images, keep the artwork full width and leave about 5% clear space above the headline and below the footer logos to allow for feed cropping. Adjust spacing and text layout while preserving cartoon Jerry’s original proportions.

# Web updates

Whenever you add an article, glossary entry or Amazon pick, update the giveaway Topic of the Day list in `jwm/webapps/ROOT/src/main/webapp/WEB-INF/daily-topics.tsv`. Append the next Central date with a unique topic token, preserve existing dates and links, and verify DailyTopicsTest passes.

After each completed web update, run `mvn clean install` from `jwm/` using the default staging profile. This syncs images and deploys the WAR to staging. Check both the Maven result and the Tomcat deployment response and report any failure or unverified deployment. Do not select production unless explicitly requested.

# PostgreSQL and Flyway

- Keep one ordered migration history in `jwm/db/migrations/VNNN__description.sql` for both `pjrv_staging` and `pjrv_prod`. Include schema, grants and shared reference data in Git. Never edit applied migrations. Add a forward correction. Keep test fixtures, customer records, entries, secrets and environment settings out of migrations.
- Handle migration authoring, staging tests and release reconciliation for the user. From the repository root run `wsl.exe -d Ubuntu -- bash jwm/db/staging.sh` for status. Append `migrate` to apply pending staging changes and validate. Review pending SQL first. Maven install does not migrate. Never run Flyway clean, automatic baseline or blind repair.
- Use dedicated migration owners and restricted runtime accounts. Keep credentials on the host outside Git, Maven and WAR files. Never use James credentials for application access or Flyway.
- For an explicitly authorized production release, verify the exact staged revision, target database, recent restorable backup, migration history, pending SQL and rollback plan before applying the same migrations with production-only credentials. Stop on drift or failed checks. Validate, verify reference data and smoke-test the app. Report versions and failures. Keep schema changes compatible with the previous WAR until cutover. Never copy staging data into production.

# Search visibility

- Give each public page a specific title, a useful unique meta description, one descriptive H1 and logical subheadings. Use readers’ words naturally. Avoid keyword stuffing and meta keywords.
- Render important content and ordinary links in HTML before JavaScript runs. Use descriptive link text, useful image alt text and stable URLs. Preserve old links when changing navigation.
- Use the shared head and SearchFilter for absolute production canonicals and accurate JSON-LD. Verify new public routes appear in the generated sitemap. Exclude redirects, duplicate views, errors and private pages. Give each distinct results page its own URL and canonical.
- Maintain terms in assets/glossary.json with unique, stable lowercase hyphenated IDs and valid categories. Check the generated term pages, related links, DefinedTerm data, category and A–Z views, pagination and legacy bookmarks.
- Keep staging out of search. Preserve the staging X-Robots-Tag and HTML noindex directives. Allow crawlers to read those directives, while excluding separately served staging images in robots.txt. Never advertise staging URLs as canonical or in the sitemap.
- After deploying, check the rendered HTML, structured data, robots.txt, sitemap.xml and indexing headers on the target environment. Production public pages must stay indexable.
