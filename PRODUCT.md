# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

Primary user: an IT candidate preparing for an upcoming interview. They open the product to find a company and the questions that actually come up, so they can prepare from other candidates' experience.

Secondary users:
- A candidate who has just finished an interview and submits a review: company, vacancy, and the questions they were asked.
- A moderator who reviews submissions, resolves company and question matches, and decides whether a review is published.

The primary audience is expected to change later. The replacement audience is not decided yet.

## Product Purpose

InterviewPulse is a public catalog of real interview questions, hiring stages, and candidate experience for IT roles. A visitor can search companies and questions, inspect how often a question appears, and see which companies asked it.

Success means a candidate can prepare from published interview evidence, and a submitted review reaches that catalog only after moderation.

## Positioning

The catalog is built from moderated candidate submissions, not from editorial question lists. Similar question wording is matched into canonical questions, and search tolerates typos. Neighboring job boards and generic interview-prep lists do not share this submission-and-moderation loop.

## Operating Context

The product is intended as a real public web service for candidates.

Typical flows:
- Browse and search companies, questions, technologies, and tracks without signing in.
- Sign in or register, then submit a review with company, interview date, track, grade, technologies, and questions.
- Track one's own reviews and their moderation status.
- A moderator approves or rejects a submission, linking or creating the company and canonical questions.

The current runnable environment is a local stack: React client, API gateway, question service, PostgreSQL, Keycloak, and Meilisearch. Demo accounts exist for local use (`user`, `moderator`). Google sign-in is optional.

## Capabilities and Constraints

Confirmed:
- Public catalog: companies, company stats, ranked questions, question pages, and search.
- Search suggestions and typo correction for companies, questions, technologies, and tracks.
- Authenticated review submission. A review includes company (existing or proposed name), interview date, track, grade, technologies, and questions.
- IT tracks only: Backend, Frontend, Mobile, QA, DevOps, Data Science, Analytics, Fullstack.
- Grades: Trainee, Junior, Middle, Senior.
- Every review goes to moderation. After a successful decision the review is published: its questions and counts enter company and question statistics, and original phrasings can appear on the question page.
- Authors see their own reviews. Moderators see the moderation queue.
- Moderators can create companies, edit companies, and remember a proposed company name as an alias.
- Frontend talks to the backend only through the API gateway. Auth uses `Authorization: Bearer <token>`.
- Do not invent reviews, counts, testimonials, contacts, or About/Contacts pages. Those pages are currently placeholders.

Current implementation notes:
- Status `APPROVED` is labeled "Опубликован" in the UI.
- There is no public feed of other candidates' full review texts. After publication, visitors see catalog aggregates, question phrasings, and company/question pages. The author's own review page remains available to the author.

Open:
- Product name InterviewPulse and Russian UI are current facts, not confirmed brand commitments.
- Future primary audience is undecided.
- A formal accessibility standard is not established.

## Evidence on Hand

- Product copy and flows in `README.md` and `Client/src`.
- Local demo accounts documented in `README.md`.
- No seed catalog of real companies or reviews is in the repository.
- No testimonials, press, case studies, or public contact details.
- Header and footer links "О платформе" and "Контакты" are placeholders and must not be treated as real pages.

## Product Principles

1. Help an IT candidate prepare from questions that real candidates were asked.
2. Keep the catalog inside the confirmed IT tracks and grades.
3. Publish a review only after moderation.
4. Make search usable even with typos and incomplete names.
5. Show only evidence that exists; never fabricate catalog content, metrics, or missing pages.

## Accessibility & Inclusion

The interface language is currently Russian (`lang="ru"`). Some form controls expose combobox and calendar labels. No WCAG level or other accessibility standard has been confirmed.
