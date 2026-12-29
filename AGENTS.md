# Facebook images

Save every new or edited Facebook image in `S:\Repositories\ProfessorJerryRV\Facebook`.

# Web updates

After each completed web update, run `mvn clean install` from `jwm/` using the default staging profile. This syncs images and deploys the WAR to staging. Check both the Maven result and the Tomcat deployment response and report any failure or unverified deployment. Do not select production unless explicitly requested.

# Search visibility

- Give each public page a specific title, a useful unique meta description, one descriptive H1 and logical subheadings. Use readers’ words naturally. Avoid keyword stuffing and meta keywords.
- Render important content and ordinary links in HTML before JavaScript runs. Use descriptive link text, useful image alt text and stable URLs. Preserve old links when changing navigation.
- Use the shared head and SearchFilter for absolute production canonicals and accurate JSON-LD. Verify new public routes appear in the generated sitemap. Exclude redirects, duplicate views, errors and private pages. Give each distinct results page its own URL and canonical.
- Maintain terms in assets/glossary.json with unique, stable lowercase hyphenated IDs and valid categories. Check the generated term pages, related links, DefinedTerm data, category and A–Z views, pagination and legacy bookmarks.
- Keep staging out of search. Preserve the staging X-Robots-Tag and HTML noindex directives. Allow crawlers to read those directives, while excluding separately served staging images in robots.txt. Never advertise staging URLs as canonical or in the sitemap.
- After deploying, check the rendered HTML, structured data, robots.txt, sitemap.xml and indexing headers on the target environment. Production public pages must stay indexable.
