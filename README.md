# OnboardOne – Java Employee Onboarding Portal (Educational Demo)

OnboardOne is a fictional Spring Boot application built for Java learning. It demonstrates a candidate onboarding workflow inspired by common enterprise onboarding patterns and the visual references shared in this conversation. It is **not affiliated with Cognizant** and does not use Cognizant's official logo, branding, website, recruitment content or identity. All candidate, offer and document information must be fictional.

## Technology
- Java 17+
- Spring Boot 3.4.5
- Spring MVC + Thymeleaf
- Spring Security (BCrypt password hashing for candidate accounts)
- Spring Data JPA + H2 file database
- HTML, CSS and responsive layouts
- Maven

## Features included
### Candidate
- Secure login and logout
- Candidate home dashboard with joining journey and six information tiles
- Offer acceptance / decline form
- Downloadable fictional sample offer letter PDF
- Joining date, contact-time, phone and work-location preferences
- Recruiter query demo form
- BGV document upload (PDF/JPG/PNG, max 5 MB)
- Uploaded document history and status
- Three-stage progress page: Background Verification → Pre Joining → Onboarding Pass

### Administrator
- Separate ADMIN role and protected Admin Console
- Create candidate username and temporary password
- Candidate accounts stored in the H2 database
- View submitted offer responses
- View uploaded sample documents
- Approve or reject uploaded demo documents

## Requirements
- JDK 17 or later
- Maven 3.8+

## Run from command line
Open a terminal in the folder containing `pom.xml`:

```bash
mvn clean spring-boot:run
```

Then open: http://localhost:8080

To build a runnable jar:

```bash
mvn clean package
java -jar target/onboardone-portal-1.0.0.jar
```

## Demo credentials
| Role | Username | Password |
|---|---|---|
| Administrator | `admin` | `Admin@12345` |
| Candidate | `candidate` | `Candidate@12345` |

The admin account is a local demonstration account configured in `PortalUserDetailsService`. The candidate account is seeded into the local H2 database on first startup. The admin can create additional candidate accounts from **Admin Console**.

## Main routes
- `/login` – sign in
- `/dashboard` – candidate dashboard
- `/offer` – offer response
- `/bgv` – BGV document upload
- `/prejoining` – progress / confirmation page
- `/admin` – admin console (ADMIN role only)
- `/h2-console` – local H2 console (development only; do not expose publicly)

## Data and file locations
- H2 database: `./data/onboardone`
- Uploaded demo files: `./demo-uploads`
- Offer letter PDF: `src/main/resources/static/documents/OnboardOne-Sample-Offer.pdf`

The database and demo uploads persist locally between restarts. Use only synthetic test data. The app stores uploaded files locally and checks file extension and size; this is not sufficient security for production document handling.

## Import into Eclipse / IntelliJ
1. Extract the ZIP file.
2. Open Eclipse → **File → Import → Maven → Existing Maven Projects**.
3. Browse to the extracted `onboardone-final` folder and select its `pom.xml`.
4. Finish the import and wait for Maven dependencies to resolve.
5. Run `OnboardOneApplication.java` as a Java Application, or run `mvn spring-boot:run` in the project terminal.

## Important educational / security limitations
- The portal is a local learning prototype, not a production HR/BGV platform.
- Do not upload real Aadhaar, PAN, passport, bank, education, employment or other sensitive documents.
- Email OTP, recruiter email delivery, real identity verification, malware scanning, encryption-at-rest, cloud object storage, retention/deletion workflows, MFA, account lockout, audit logging and production secrets management are not implemented.
- Change all demo credentials before any demonstration outside your own machine.
- Do not deploy this demo publicly or use it to collect real candidate data.
