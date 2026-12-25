# Medical Store Manager (Android App)

Offline-first native Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room SQLite**, and Android's built-in **PdfDocument** engine.

Developed by **EK software** (`software by EK software`).

---

## Features

1. **Purchased Stock / Inventory Management**
   - Automatic `S.No` (1, 2, 3, ...)
   - Automatic Medicine `Code` (`MED-0001`, `MED-0002`, ...)
   - Medicine `Name`
   - `Purchased Price per Box` stored with 2-decimal precision (e.g. `50.00`, `1024.00`)
   - `Purchased Amount / Stock` in boxes (with quick restock, edit, delete, search, and low-stock alerts ≤ 5 boxes)

2. **Sale Invoice Creation**
   - Big **Create Sale Invoice** button on the Dashboard
   - **Smart Autocomplete**: Type **2 or more letters** of a medicine name (or code) to see live suggestions from saved stock
   - Select medicine to see its code, purchased cost per box, and remaining stock
   - Enter:
     - Selling price per box (decimal)
     - Quantity (boxes) — validates against available stock including items already in the cart
     - Percentage Discount (`%`)
     - Tax (`%`) — **optional (can be left empty)**
   - **Exact Tax Formula**: Tax is calculated **on the amount AFTER discount**
     - `Gross = Selling Price × Qty`
     - `Discount Amt = Gross × (Discount % / 100)`
     - `After Discount (Taxable) = Gross − Discount Amt`
     - `Tax Amt = After Discount × (Tax % / 100)`
     - `Net Total = After Discount + Tax Amt`
     - `Profit = After Discount − (Purchase Price × Qty)`
   - **Add Another Item** & **Checkout** buttons
   - **Final Review Screen** before submitting (edit/remove items, add optional customer name, review full invoice totals)
   - Submitting saves invoice to **Selling History** and deducts sold boxes from inventory atomically inside a Room transaction

3. **PDF Bill Download & Share**
   - Built-in A4 multi-page PDF generator (`PdfGenerator.kt`) with no third-party PDF dependencies
   - Includes all medicine details, S.No, code, quantity, rate/box, gross, discount (% & amt), taxable/after-discount amount, tax (% & amt), net amount, total discount, total gross price, and net payable amount
   - Footer on bills & reports:
     ```
     Hitesh Kumar
     03337209011
     software by EK software
     ```
   - Saves PDFs directly to `Downloads/MedicalStore/` and supports instant **Open / Share** (WhatsApp, Print, Drive, etc.)

4. **Selling History & Profit Reports**
   - Browse all invoices (filter by All Time, Today, This Month; search by invoice #, customer, or medicine)
   - View detailed breakdown of any invoice, re-download/share its PDF, or delete with optional stock restoration
   - **Download Complete History PDF** containing all invoices, medicine details, and profit summary
   - **Profit Analytics**:
     - Profit for **any specific day** (date picker)
     - Profit **per month** (month/year selector + daily breakdown list)
     - **All Time** totals
     - Shows both **Amount (`Rs.`)** and **Percentage (`%`)** — both **Profit Margin %** (`Profit ÷ Net Sales`) and **Markup / ROI %** (`Profit ÷ Cost`)

---

## How to Get the APK

### Option 1: GitHub Actions Cloud Build (Recommended — No Android Studio needed!)
This project includes [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml), which builds the APK automatically on GitHub's servers.

1. Create a new repository on [GitHub](https://github.com/new) (public or private).
2. Upload the contents of this `medical-store-android` folder (including `.github/workflows/build-apk.yml`) to the repository root (`main` branch).
   - *Tip: If uploading via browser drag-and-drop, make sure hidden folder `.github` is included. If GitHub skips `.github`, click **Add file → Create new file**, name it `.github/workflows/build-apk.yml`, and paste its contents.*
3. Open the **Actions** tab on your GitHub repo and wait ~2–4 minutes for **Build Android APK** to turn green ✅.
4. Download **`MedicalStoreManager.apk`** either from:
   - The **Releases** page (**Medical Store Manager APK (Latest)**) — direct phone download link!, **OR**
   - Inside the workflow run under **Artifacts → `MedicalStoreManager-APK`**.
5. Transfer/download the `.apk` on your Android phone, tap it, allow "Install unknown apps" if asked, and install!

### Option 2: Android Studio
1. Install **Android Studio** (includes JDK 17 and Android SDK).
2. Open the folder:
   ```
   d:\home managment system\medical-store-android
   ```
3. Wait for Gradle Sync to finish.
4. Connect your Android phone (USB Debugging ON) or start an emulator and click **Run ▶**, **OR** go to:
   **Build → Build Bundle(s) / APK(s) → Build APK(s)**
5. Find the generated APK at:
   ```
   app/build/outputs/apk/debug/app-debug.apk
   ```

### Option 3: PowerShell Script (after installing JDK 17+ & Android SDK)
```powershell
cd "d:\home managment system\medical-store-android"
.\build-apk.ps1
```

---

## Project Structure

- `app/src/main/java/com/eksoftware/medicalstore/data/` — Room entities, DAOs, DB, Repository
- `app/src/main/java/com/eksoftware/medicalstore/domain/` — `BillingCalculator`, `Formatters`, `DraftInvoiceItem`, `ProfitSummary`
- `app/src/main/java/com/eksoftware/medicalstore/pdf/` — `PdfGenerator` (A4 invoice bills & history/profit reports)
- `app/src/main/java/com/eksoftware/medicalstore/ui/` — Material 3 theme, navigation, ViewModel, and all 8 Compose screens
- `app/src/test/java/com/eksoftware/medicalstore/BillingCalculatorTest.kt` — Unit tests verifying post-discount tax math and profit calculations

---

## Customizing Currency Symbol

If you want to change `Rs.` to another symbol (e.g., `$`, `₹`, `PKR`), edit `CURRENCY_SYMBOL` in:
`app/src/main/java/com/eksoftware/medicalstore/domain/Formatters.kt`
