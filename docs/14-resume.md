# 14 · Review a résumé before sharing text

The résumé analyser has two independent jobs. PDFBox reads a PDF on the Java server so Java can compare the document with your selected career. Optionally, Gemini can suggest writing improvements based on an excerpt you approve.

## Try it without an API key

1. Create a fictional text document with a heading, a made-up email such as `example@example.org`, and the sentence “I worked on the development of a Java timetable.” Export it as a PDF with selectable text.
2. In **Résumé analyser**, select your file and choose **Analyse résumé**. The default request compares the original PDF on the app server. The writing check suggests “Contributed to developing a Java timetable.” It keeps the shared nature of the work. Review any suggestion against the original.
3. Choose **Preview text for Gemini**. Check that the email has become `[email]`. Edit the excerpt to remove college names, addresses, roll numbers or other identifiers. Some may evade masking. This preview is possible without an API key.
4. Check the approval box, then edit another word. The box should clear immediately. Selecting another PDF also clears it. Choose **Discard preview** to stay local. To actually request external feedback, approve the final text and click **Analyse résumé**. A missing API key or unavailable provider gives labelled local guidance.

For a private demonstration, run the JAR on your own computer and use synthetic information. In the hosted preview the app server is remote. Uploading to that server is separate from asking Gemini to process text.

## How the request works

| Request | Multipart fields | Result |
| --- | --- | --- |
| POST /api/v1/placement/resume/preview | file | Career, masked excerpt and a flag showing if it was shortened. No provider request or saved report. |
| POST /api/v1/placement/resume | file and allowGemini=false | A local comparison of the original document. |
| POST /api/v1/placement/resume | file, allowGemini=true and review with media type application/json | Local comparison, plus an attempt to obtain feedback using the reviewed text and selected career. |

All three requests require the student's bearer token. The JSON part named `review` contains two fields. Use the career returned by the preview.

```json
{"career":"Java Backend Developer","excerpt":"Contributed to developing a Java timetable."}
```

In the browser's Network tab, inspect the request using fictional data. The optional JSON part is absent from a local comparison. A preview is never an authorisation to send the text. For external feedback the server requires explicit consent, the career and a non-empty reviewed excerpt of up to 6,000 characters. It refuses obvious remaining identifiers or a changed career. The provider receives the selected role and approved text along with the writing instructions. The PDF stays on the application server during processing. The comparison uses the whole original PDF even if you remove a skill from the approved excerpt.

## Follow the implementation

- `frontend/src/placement/index.jsx` manages the selected PDF, editable preview and one-time consent. An edit, a replacement or a submission clears the approval.
- In `backend/src/main/java/in/preptoplaced/placement/`, read `PlacementController.java` to trace both routes. `ResumeReader.java` validates the PDF and limits extracted text. `ResumePrivacy.java` masks common email addresses, links, phone-like numbers and the exact profile name. It is a screening aid. Manually review every excerpt.
- `Comparison.java` checks skill terms, common headings and phrasing. `PlacementHistory.java` stores the career, matched and missing skill names, dates and consent metadata. The application does not save the PDF, excerpt or writing suggestions to its database. The provider's own retention policy applies to shared text.

## Tests and common problems

From `backend`, run `./mvnw -Dtest=ResumePrivacyTest,PlacementTest test` or `.\\mvnw.cmd "-Dtest=ResumePrivacyTest,PlacementTest" test` in Windows PowerShell. From `frontend`, run `npm test -- src/placement/Resume.test.jsx`. Test doubles verify the provider input without sending data to Google.

- **400** can indicate a missing review, an invalid excerpt or a changed target career. Preview again and recheck your redactions.
- **413 or 422** can indicate an oversized upload, encrypted file or scanned PDF. Export an unlocked, selectable-text PDF of up to 2 MB, five pages and 40,000 extracted characters.
- **A skill is missing** means the local catalogue did not find a matching term. Check synonyms or a multi-column layout in your PDF. Only list skills and achievements you can demonstrate.
