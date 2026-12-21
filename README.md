# PrepToPlaced

*From preparation to placement.*

PrepToPlaced helps Indian college students choose a technology career, build a study plan around college life and practise for campus placements.

> **Repository status**  
> This repository contains the project overview and Git exclusions. The application source and runnable package are pending upload.

## What a student can do

1. Enter current skills, interests, available study time and a target date.
2. Compare three suggested career paths from ten supported roles. Skill coverage comes from the student's recorded proficiency and the requirements for each role. It does not predict hiring outcomes.
3. Choose a role, review skill gaps and follow a daily roadmap. Adjust study hours and exam dates while keeping completed tasks.
4. Compare a résumé with role requirements, analyse a job description and plan a portfolio project.
5. Practise mock interviews and review feedback, skill checks and study activity.

## How the application works

| Component | Role |
| --- | --- |
| React, Vite and Tailwind CSS | Student dashboard, forms and interactive charts |
| Java 21 and Spring Boot | REST API, authentication, skill matching and scheduling |
| Spring Data JPA and Flyway | Local H2 database by default, with an optional PostgreSQL deployment |
| Apache PDFBox | Extracts text from uploaded PDF résumés |
| Spring AI and Google Gemini | Optional personalised guidance with a labelled rule-based fallback |

## Try a placement scenario

Imagine a second-year student who knows Java, has started learning SQL and can study for an hour each day. Choose Java Backend Developer as the target role. Compare the required skills with the student's profile, complete the first roadmap task and add an exam date. Check which tasks moved and how much study time remains before the deadline.

## Privacy

Use fictional profiles for demonstrations. Keep database files, chat encryption keys, personal documents and local environment variables out of Git. Review the résumé excerpt before consenting to external AI feedback.
