# PetCare – Android app (Kotlin)

PetCare helps pet owners build care routines, get an automatically generated daily checklist,
delegate care to a pet sitter by SMS, and save important pet places on a map (geotagging).

---

## 1. How to run it

1. Install **Android Studio** (any recent version) and open the `PetCare` folder (File → Open).
2. Wait for Gradle sync to finish. It downloads the libraries the first time, so you need internet.
   - If Android Studio offers to upgrade the Android Gradle Plugin, you can say **"Don't remind me"**.
     The pinned versions (AGP 8.5.2, Kotlin 1.9.24, Gradle 8.7) work together.
3. Pick an emulator (**Pixel, API 34 with Google Play** is a good choice) or plug in a phone.
4. Press **Run ▶**.
5. Sign up, then open the **⋮ menu → Load demo data** to fill the app with Emily's pets Max and Luna,
   their routines, 4 places in Kathmandu and 2 expenses. This is handy for the demo video.

No API keys and no Firebase setup are needed. The map uses OpenStreetMap.

**Run the unit tests:** right-click `app/src/test/.../LogicTest.kt` → *Run 'LogicTest'*
(or `./gradlew test`). They cover the checklist generator, the scheduling rules, the daily reset and the SMS builder.

### Emulator tips for the demo
* **Location:** emulator `⋯` → *Location* → search "Kathmandu" → *Set location*, then tap *Save my location* on the map.
* **SMS:** start a second emulator. Its number is its port, e.g. `5556`. Send the delegation SMS to `5556`.
* **Shake:** emulator `⋯` → *Virtual sensors* → *Move*, then drag quickly to shake the phone.
* **Camera:** the emulator camera shows a virtual room, which is fine for testing.

---

## 2. Marking grid → where each part is

| Feature (marks) | Where in the app | Main code |
|---|---|---|
| **Delegation via SMS (10)** | Home → *Delegate (SMS)*, or the Delegate button on a pet profile | `ui/DelegateActivity.kt`, `logic/SmsBuilder.kt` |
| **Registration / Login (8)** | Welcome → Sign up / Log in | `ui/AuthActivities.kt`, `util/Core.kt` (hashing, validation, session) |
| **Edit items (8)** | Tap any pet / task / place / expense | `PetFormActivity`, `TaskFormActivity` (same screen for add & edit) |
| **Create pet care routine (8)** | *Add care task* | `ui/TaskActivities.kt` → `TaskFormActivity` |
| **Home screen (6)** | Welcome screen (Login / Sign up) + dashboard | `WelcomeActivity`, `ui/HomeActivity.kt` |
| **Delete (4)** | ⋮ on a row, swipe left on the checklist, long-press a pet card | `TaskActions.confirmDelete`, `util/DataOps.kt` (`PetDeleter`) |
| **Mark as completed (4)** | Checkbox or swipe right on *Today's checklist* | `TaskDao.setCompleted`, `logic/Schedule.kt` |
| **Desirable feature: Geotagging (12)** | Home → *Geotagging* | `ui/GeoActivities.kt` |
| Extras (not marked) | Expenses, notification reminders, shake to reset | `ExpensesActivity.kt`, `reminders/Reminders.kt` |

### What each feature includes
**Home (6)**
* Welcome screen with **Log in** and **Sign up** buttons. It is skipped automatically if you are already logged in.
* Dashboard with a greeting that uses your name, today's date, a progress bar ("3 of 5 tasks done today"),
  pet cards, today's pending tasks (you can tick them here) and quick-action buttons.
* Empty states, e.g. "No pets yet – tap Add pet…".

**Registration / Login (8)**
* `registerUser()`: name, email, phone, password and confirm password are validated. The email format is
  checked, the password must have at least 6 characters, the phone number must have 7–15 digits, and
  duplicate emails are rejected.
* `loginUser()`: shows separate errors for "No account found with this email" and "Incorrect password".
* Passwords are **hashed with PBKDF2 and a random salt**, so the password itself is never stored.
* You stay logged in between launches (`SessionManager`). Log out is in the toolbar.
* "Forgot password?" resets the password after checking your email **and** registered phone. A loading spinner shows while it works.

**Pets**
* Add, edit and delete pets. Each pet has a photo from the **camera** (runtime permission) or the **system photo picker**.
* Vaccinations and medical records are stored as **lists** that you edit as chips.

**Create routine (8)**
* Fields: task name, category (Feeding / Exercise / Grooming / Medication / Healthcare / Other), time picker,
  frequency (**Daily / Weekly on a weekday / Monthly on day N / Once on a date**), duration,
  **required supplies** (e.g. "Frontline pipette"), notes, optional image, optional **location** and an optional reminder.
* `ChecklistGenerator.generateTodayChecklist()` keeps the tasks due today, **groups them by pet and then by category**,
  and sorts them by time ("Dog care – Max → Feeding → …"). This is what makes it a checklist generator rather than a plain list.

**Edit (8)**
* One form handles both add and edit. When it is opened with an ID, it loads the record and **pre-fills every field**,
  and Save becomes UPDATE instead of INSERT.

**Delete (4)**
* There is always a **confirmation dialog**, then a **Snackbar with Undo**.
* **Cascade delete:** deleting a pet removes its tasks and expenses through `ForeignKey.CASCADE`, so there are no orphan rows.
  Undo restores all of them.

**Mark as completed (4)**
* Ticking a task saves `isCompleted` + `completedDate` to the database, so the tick **survives an app restart**.
* Done tasks get a strike-through, and both the progress bar and the per-pet counter ("2/3 done") update.
* **Daily reset without a background job:** a task only counts as done if `completedDate == today`, so tomorrow it shows as pending again.
* Gestures: swipe right = done, swipe left = delete, **shake the phone = reset today's checklist** (after a confirmation).

**Delegation via SMS (10)**
* Choose the pet and **what to send: today's checklist, the whole routine, or medication only**.
* Type the number or **pick it from Contacts** (`ContactsContract`, so no READ_CONTACTS permission is needed).
* `buildSmsMessage()` builds readable text with times, tasks, supplies, place, notes, diet and allergies.
* The **editable preview** shows the character count and the number of SMS parts.
* Two ways to send:
  1. **Open in SMS app**: `Intent.ACTION_SENDTO` with `smsto:`. No permission is needed.
  2. **Send directly**: `SmsManager` with the `SEND_SMS` runtime permission. Long messages are **split into parts** (`divideMessage` + `sendMultipartTextMessage`).
* The message uses plain characters only. One emoji would switch the SMS to Unicode, where a part holds 70 characters instead of 160.

**Geotagging (12)**
* A map with **markers coloured by category** (vet = red, groomer = purple, park = green, shop = orange, shelter = blue) and a legend.
* Add a place by **long-pressing the map** or with **Save my location** (GPS).
* The **location permission is handled properly:** if you deny it, a message explains that long-press still works,
  and if you deny it permanently, a **Settings** shortcut appears. It also detects when GPS is switched off.
* Tap a marker to get **Get directions** (opens Google Maps), **Edit** or **Delete**. The places list offers the same actions.
* **Tasks can be linked to a location** (e.g. Vet check-up → Happy Vet Clinic), and *Show location on map* opens that place.

## 2a. Design & extra features (version 2)

**Look and feel**
* A custom design system with a warm cream background, teal hero headers with a drawn **paw-print pattern**, coral accents,
  and a colour for every category (Feeding = coral, Exercise = green, Grooming = purple, Medication = pink, Healthcare = blue).
* The **Nunito** font is bundled under the Open Font License (see `FONT_LICENSE_OFL.txt`) and used across the whole app.
* Cards and fields are rounded, and full **dark mode** colours are included.
* Motion:
  * a spinning, springy logo on the splash screen
  * floating pets on the welcome screen
  * staggered "rise in" animations on every screen
  * slide transitions between screens
  * a pop and a vibration when you tick a task
  * a **confetti burst** when the last task of the day is done
* Dashboard: a greeting with initials avatar, a **progress ring** with "Next: Walk Max at 6:00 PM",
  pastel pet cards, six colourful quick-action tiles, and a **live mini-map** of your saved places.
* The pet profile has a large photo header, stat tiles for age, weight and species, and vaccination and medical records shown as chips.
* Expenses shows a **colour-coded spending bar** for the month.

**Shake gestures** (accelerometer, `ShakeDetector` + `ShakeWatcher`, listening only while the screen is visible)

| Where | Shake does |
|---|---|
| Home dashboard | Emergency shortcut: "🚑 Need a vet fast?", which opens the map at the **nearest saved vet** |
| Map | Finds the nearest vet immediately, zooms to it and offers **Get directions** |
| Today's checklist | Resets today's ticks (after a confirmation) |

Every shake gives haptic feedback. Each action also has a button, so the demo works even if shaking the emulator is awkward.

**Map**
* A mini-map on the dashboard, and the full map with **filter chips** that show or hide each category.
* **Nearest vet**: the Haversine formula (`logic/Geo.kt`, unit tested) finds the closest saved vet to your GPS position.
  If no vet is saved, the app offers to search "vets near me" in Google Maps.
* **Distance** from you is shown on every place, and the places list is sorted by distance.

---

## 3. Design decisions (for the "Functionality" section of the report)

* **Language & UI:** Kotlin, XML layouts with ViewBinding, and Material Design 3 components
  (cards, text fields with inline errors, Snackbar with Undo, FABs, time and date pickers).
* **Storage: Room (SQLite).** I chose local storage over Firebase because:
  the app works **offline** (pet care happens at home or in the park with poor signal), it needs no account or API key setup,
  the SQL is checked at compile time, and foreign keys give real **cascade deletes**.
  *Trade-off:* data is not synced between devices. The brief encourages cloud storage, so the DAO layer
  is kept separate, which means it could be replaced with Firestore later without changing the screens.
* **Map: OpenStreetMap (osmdroid)** instead of the Google Maps SDK, because it needs no API key or billing account,
  so the demo always works. **Directions** still open Google Maps.
* **Reactive UI:** the DAOs return Kotlin `Flow`s, so every screen updates automatically when the data changes
  (for example, ticking a task updates the dashboard progress straight away).
* **Database tables:** `users 1─* pets 1─* tasks *─0..1 places`, `users 1─* places`, `pets 1─* expenses`.

---

## 4. Suggested demo flow (10–15 min)

1. Open the app: splash screen, then the Welcome screen with Login / Sign up.
2. Try to register with errors (empty fields, a bad email, a 3-character password, mismatched passwords), then register **Emily** properly.
3. Add **Max** with a camera photo and vaccinations. Then use *Load demo data* to save time.
4. Create a routine task: *Flea treatment*, Healthcare, Monthly day 15, supplies "Frontline pipette", with a reminder.
5. Open **Today's checklist**: it is grouped by pet and category. Tick tasks, watch the progress bar, swipe right, then **restart the app to show the ticks are saved**.
6. Edit a task (Feed Max 8:00 → 7:30) and show that the form is pre-filled.
7. Delete a task: confirmation, then Undo. Delete a pet to show the cascade delete, then Undo.
8. **Delegate:** pick Daniel from Contacts, switch between Today / Whole routine / Medication only, edit the preview, and send it (show it arriving on the second emulator).
9. **Geotagging:** deny the location permission once to show the handling, long-press to add a vet, Save my location, the coloured markers, Get directions, and the task linked to Happy Vet Clinic.
10. **Shake on the dashboard**: the emergency dialog opens the map, which zooms to the nearest vet with directions. Shake on the map does the same.
11. Tick the last task of the day to show the confetti, then shake on the checklist to reset it.
12. Toggle dark mode to show the dark theme, then mention the known limitations below.

---

## 5. Test table (fill in "Actual" while testing)

| # | Test | Input | Expected result |
|---|---|---|---|
| 1 | Register with empty fields | all blank | An error under each field, no account created |
| 2 | Register with an invalid email | `emily@` | "Enter a valid email" |
| 3 | Short password | `123` | "Password must be at least 6 characters" |
| 4 | Passwords don't match | `abcdef` / `abcdeg` | "Passwords do not match" |
| 5 | Duplicate email | an existing email | "An account with this email already exists" |
| 6 | Login with an unknown email | `nobody@mail.com` | "No account found with this email" |
| 7 | Login with the wrong password | | "Incorrect password" |
| 8 | Stay logged in | close and reopen the app | Goes straight to Home |
| 9 | Add pet without a name | | "Please enter the pet's name" |
| 10 | Camera permission denied | Deny | Message shown, gallery still works |
| 11 | Add a weekly task | Wednesday | Appears on the checklist only on Wednesdays |
| 12 | Monthly task on day 31 | in a 30-day month | Appears on the 30th |
| 13 | Edit task | 8:00 → 7:30 | Form pre-filled, new time shown |
| 14 | Delete pet | Max | Confirmation, then Max and his tasks are removed, Undo restores them |
| 15 | Complete a task and restart | tick, then kill the app | The tick is still there |
| 16 | Next day | change the date on the device | Daily tasks are pending again |
| 17 | SMS with an invalid phone | `12ab` | "Invalid phone number" |
| 18 | SMS without a contact | tap Open in SMS app | The SMS app opens with the text filled in |
| 19 | Very long SMS | whole routine | Counter shows several parts, all arrive in order |
| 20 | SEND_SMS denied | Deny | Message suggests "Open in SMS app" |
| 21 | Location denied | Deny | Snackbar shown, long-press still adds places |
| 22 | GPS turned off | Save my location | "Location is turned off…" |
| 23 | No internet on the map | airplane mode | Markers still shown, map tiles are blank or cached |
| 24 | Shake on checklist | shake the device | Reset confirmation dialog |
| 25 | Shake on home | shake the device | "Need a vet fast?" dialog, then the map opens at the nearest vet |
| 26 | Nearest vet with none saved | delete all vets, tap Nearest vet | Offers "Search vets near me" |
| 27 | Map filter | untick "Park" | Park markers disappear and the subtitle count updates |
| 28 | Finish all tasks | tick the last one | Ring reaches 100% and confetti bursts |
| 29 | Dark mode | switch the system theme | All screens readable in dark colours |

---

## 6. Known limitations / unresolved issues (show these in the video)

* Data is stored only on the device. There is no cloud sync, and uninstalling the app deletes everything.
* Password reset is offline (email + phone check), which is weaker than an emailed reset link.
* On Android 12+ reminders can arrive a few minutes late, because the app does not ask for the exact-alarm permission.
* In the SMS screen, changing the pet, the scope or the recipient's name regenerates the preview and discards manual edits.
* Undoing a deleted place restores the place but not its links to tasks.
* Map tiles need internet the first time an area is viewed.
* "Nearest vet" measures straight-line distance, not road distance.
* A very strong shake can be triggered accidentally while walking, which is why every shake action asks before doing anything.

---

## 7. Project structure
```
app/src/main/java/com/petcare/app/
├── PetCareApp.kt              app start: notification channel + map config
├── data/                      Room entities, DAOs, database, constants
├── logic/                     pure Kotlin rules: Schedule, ChecklistGenerator, SmsBuilder, Geo (distance)
├── reminders/                 AlarmManager scheduling, notification + boot receivers
├── util/                      session, hashing, validation, photo picker, chips, shake detector, delete/undo, demo data
└── ui/                        activities + RecyclerView adapters
app/src/test/.../LogicTest.kt  unit tests
```
