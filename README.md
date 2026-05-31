# InvoicePro 📊

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.0-blue.svg?style=flat&logo=kotlin)](https://kotlinlang.org)
[![Platform](https://img.shields.io/badge/Platform-Android-green.svg?style=flat&logo=android)](https://developer.android.com)
[![Compose](https://img.shields.io/badge/Jetpack_Compose-M3-purple.svg?style=flat)](https://developer.android.com/jetpack/compose)
[![License](https://img.shields.io/badge/License-MIT-lightgrey.svg?style=flat)](LICENSE)

An elegant, high-performance, and feature-rich offline-first Mobile Invoice Builder built exclusively with **Kotlin**, **Jetpack Compose (Material-3)**, and **Room Database**. Designed for freelance professionals, small consulting agencies, and independent business owners who desire seamless billing workflows, real-time metrics, dynamic branding customization, and high-fidelity PDF exports.

Primary creator and lead software engineer: **Shaan**.

---

## 🌟 Key Features

*   **📱 Modern Fintech UI/UX**: Designed adhering strictly to Material Design 3 guidelines. Includes adaptive dark & light theme alignments, deep gradients, modern typography curves, and highly responsive interactions.
*   **📊 Real-time Financial Diagnostics**:
    *   **KPI Metrics Row**: Displays instant totals of overall *Billing*, *Paid Revenue*, and *Pending Collections*.
    *   **Payments Distribution Index**: A custom-designed stacked collection visualizer displaying the precise proportional cash collection progress (Paid vs. Pending).
*   **🎨 Custom Studio Branding Customizer**: Allows users to customize business assets on-the-fly. Choose from luxurious premium design systems:
    *   🌌 *Deep Cosmic* (Vibrant Blue Elements)
    *   🍃 *Forest Green* (Emerald Elements)
    *   🔥 *Sunset Ochre* (Amber/Orange Elements)
    *   🌸 *Velvet Rose* (Exquisite Pink Elements)
    *   👑 *Royal Indigo* (Royal Purple Elements)
    *   🌑 *Minimal Graphite* (Sleek Clean Slate)
*   **📁 Advanced Document & Identity Management**:
    *   **Complete Clients DB**: Searchable directory to manage profile records, including local tax rates (%), metadata parameters, and regional notes.
    *   **Search Engine**: Instant filtering across the Dashboard and Client indexes. Matches client name, ID, or company affiliation.
    *   **Instant Invoice Duplication**: One-click action to duplicate complex invoice structures, saving significant drafting time.
    *   **Cycle Status Engine**: Direct tap on invoice status badges to easily toggle through *Draft*, *Sent*, *Paid*, or *Past Due* workflows.
*   **📄 Professional PDF Generation & Exporting**: Custom canvas-measured generation logic to assemble, format, and render beautifully structured invoices into legal, print-ready, high-resolution PDF documents. 
*   **🤖 Intelligent AI-Powered Invoice Consulting**: Directly integrates with Google Gemini API models to analyze invoices, forecast payment cycles, suggest payment structures, or generate customized client reminders with professional copy.
*   **💾 Robust Offline Architecture**: Secure local SQLite storage using Room persistence with KSP code-generation. Zero external server requirements for core invoicing functions.

---

## 🛠 Tech Stack

*   **Language:** Kotlin
*   **UI Framework:** Jetpack Compose (Declarative UI) with Material Design 3
*   **Architecture:** Clean Architecture with MVVM (Model-View-ViewModel) pattern
*   **Local DB:** Room Database (SQLite + Flow integration)
*   **Code Generation:** KSP (Kotlin Symbol Processing)
*   **API Client:** Retrofit 2 + kotlinx.serialization to integrate Gemini APIs safely
*   **Asynchronous Engine:** Kotlin Coroutines & Reactive Flow
*   **Build System:** Gradle (Kotlin DSL - `.gradle.kts`) with central Version Catalogs

---

## 📂 Project Architecture

The codebase relies on modern modular segregation inside `/app/src/main/java/com/example/`:
```text
com.example
├── data/           # Database Models, Daos, Room Database setup, and Repositories
├── pdf/            # Mathematical high-fidelity PDF generation canvas & print systems
├── ui/             # Composable UI layers, customizable themes, and screen definitions
└── InvoiceViewModel.kt  # Unified state machine processing core functional user journeys (CUJs)
```

---

## 🚀 Setup & Build Instructions

### Prerequisites
1.  Android Studio (Ladybug or newer recommended)
2.  JDK 17 or higher
3.  Android SDK (API Levels 24 to 36)

### Local Development Steps
1.  **Clone the Repository**:
    ```bash
    git clone https://github.com/shaan/InvoicePro.git
    cd InvoicePro
    ```
2.  **Environment Setup**:
    Rename `.env.example` in the project root to `.env` or configuration properties. Set your private API keys safely without checking them into version control:
    ```ini
    GEMINI_API_KEY=your_actual_gemini_api_key_here
    ```
3.  **Compile the Project**:
    Open the directory in Android Studio. Wait for the Gradle project sync to complete. Click the **Run 'app'** button or use the Terminal:
    ```bash
    gradle assembleDebug
    ```

### Distribution & App Store Publishing
The project is completely configured and optimized for distribution and publication to the **Google Play Store**:
*   **Unique Application ID**: Configured securely under standard developer naming space (`com.shaan.invoicepro`).
*   **Universal Adaptive Icon**: Includes layered vector foreground (`ic_launcher_foreground.xml`) and background mesh assets (`ic_launcher_background.xml`) supporting adaptive icon masks on modern devices.
*   **Signing Configuration**: Prepared for release key integration. You can provision your certificate properties using standard environmental definitions at compile time:
    ```bash
    export KEYSTORE_PATH="/path/to/my-release-key.jks"
    export STORE_PASSWORD="your-keystore-password"
    export KEY_PASSWORD="your-key-password"
    gradle assembleRelease
    ```

---

## 🛡 License & Disclaimer

Developed and custom-crafted by **Shaan**. All rights reserved. 

The software is distributed under the [MIT License](LICENSE). Contributions, bug reports, and pull requests are welcome. Feel free to fork, customize, and tailor the solution further for your client requirements.
