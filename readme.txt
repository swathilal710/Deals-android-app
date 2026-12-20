# Potamos | Android Safety & Support Application

Potamos is a privacy-focused Android application designed to help people experiencing domestic violence or unsafe situations access support and manage personal safety resources.

The application features two alternative cover apps: **Potamo Pantry**, a recipe and grocery management app, and **Potamo Puzzles**, a puzzle game. These cover experiences provide alternative entry points to Potamos' protected safety interface, which offers access to essential support services, personal safety tools, and communication features.

## Key Features & Highlights

### 1. Cover Applications

Two alternative cover experiences provide different interfaces and functionality.

**Potamo Pantry**
- Recipe and grocery management.
- Meal planning and pantry tracking.
- Nutrition estimation for recipes using USDA food data.
- Receipt scanning and grocery information extraction using Google ML Kit.

**Potamo Puzzles**
- Interactive puzzle-based user experience.
- Alternative entry point to the protected safety interface.

### 2. Protected Safety & Support

- **Passcode Protection & Quick Exit:** Passcode-protected access to the safety interface, with a Quick Exit function for quickly leaving the protected area.
- **Fake Incoming Call Simulator:** Schedule simulated incoming calls with customizable caller information to provide an option for stepping away from uncomfortable situations.
- **Secure Documents & Event Logging:** Scan and manage important documents and maintain a timeline of important safety-related events.
- **Location Sharing & Safety Maps:** Share location information with trusted contacts when authorized, and find nearby shelters and emergency support resources using Google Maps.
- **Safety Planning & Scheduled Check-ins:** Create safety plans, coordinate check-ins, and receive relevant notifications.
- **Resource Directory & Support Chat:** Access local and Canadian support resources through an integrated directory and support messaging interface.
- **Role-Based Access:** Separate functionality and permissions for standard users, trusted contacts, and administrators.
- **Bilingual Interface:** English and French language support.

### 3. Administration & Management

- Manage support staff accounts.
- Manage user accounts and account restrictions.
- View platform analytics and usage statistics.
- Monitor authorized operational and security events.

## Technology Stack & Architecture


| Programming Language | Kotlin |
| UI Framework | Jetpack Compose, Material 3 |
| Architecture | MVVM, Repository Pattern |
| Navigation | Navigation Compose |
| Dependency Injection | Hilt |
| Build & Code Processing | KSP |
| Authentication | Firebase Authentication |
| Backend & Cloud | Cloud Firestore, Firebase Cloud Storage, Cloud Functions |
| Notifications | Firebase Cloud Messaging (FCM) |
| Local Persistence | Room Database, DataStore |
| Cryptography | Google Tink / Android cryptographic APIs |
| Document Processing | Google ML Kit Document Scanner |
| Text Recognition | Google ML Kit Text Recognition |
| Translation | Google ML Kit On-Device Translation |
| Maps & Location | Google Maps Compose, Fused Location Provider |

## Project Goals

Potamos aims to make safety resources and support services more accessible through a privacy-focused, user-centred mobile experience.

The project emphasizes user autonomy, accessible communication, and appropriate access controls for sensitive information.
