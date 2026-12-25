<div align="center">

<img src="./calculator_icon_512.png" alt="Cluay Calculator Logo" width="110" height="110" />

# Cluay Calculator — Enterprise Android Application

**Production-grade, tactile Android calculation workstation, multi-unit converter, and financial planning suite.**

[![Android SDK](https://img.shields.io/badge/Min%20SDK-24%2B-brightgreen.svg?style=flat-square&logo=android)](https://developer.android.com)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-36-blue.svg?style=flat-square&logo=android)](https://developer.android.com)
[![Language](https://img.shields.io/badge/Language-Kotlin%20100%25-7F52FF.svg?style=flat-square&logo=kotlin)](https://kotlinlang.org)
[![UI Framework](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4.svg?style=flat-square&logo=jetpackcompose)](https://developer.android.com/jetpack/compose)
[![Architecture](https://img.shields.io/badge/Architecture-MVVM%20%2B%20Clean-orange.svg?style=flat-square)](https://developer.android.com/topic/architecture)
[![License](https://img.shields.io/badge/Ownership-Proprietary%20%2F%20Internal-darkred.svg?style=flat-square)](#copyright--license)

---

</div>

## 📌 Executive Summary

**Cluay Calculator** is an enterprise-level Android application offering high-precision arithmetic, currency exchange processing, unit conversion, and complex financial analysis tools. Built using a reactive MVVM architecture with **100% Jetpack Compose**, the codebase is optimized for performance, scalability, maintainability, and tactile user feedback.

---

## 🚀 Key Modules & Capabilities

### 1. 🧮 Core Calculator Engine
* **Standard & Scientific Calculation**: Real-time expression parsing supporting trigonometric, logarithmic, factorial, exponential operations, and mathematical constants (`π`, `e`).
* **Expression Evaluator**: Isolated domain engine handling operator precedence, error recovery, and precision formatting.
* **Calculation History**: Persistent state tracking for reviewing, clearing, and re-using calculation histories.

### 2. 🪟 Floating Mini Calculator (System Overlay Service)
* **Foreground Overlay Service**: `FloatingCalculatorService` enables a persistent floating window widget over other Android applications using `SYSTEM_ALERT_WINDOW`.
* **Android 14+ / API 34+ Compliant**: Configured with `FOREGROUND_SERVICE_SPECIAL_USE` permissions and lifecycle handling.

### 3. 💱 Currency & Financial Suite
* **Real-time Currency Converter**: Live rate updates covering **150+ international currencies** with automated offline caching via `CurrencyRepository`.
* **Loan / EMI Calculator**: Monthly installment breakdown, total interest calculations, and payment visualizer.
* **GST / Tax Calculator**: Instant net, gross, and tax component extraction with customizable tax brackets.
* **CAGR & Investment Calculators**: Compound Annual Growth Rate computations and financial projection modeling.

### 4. 📐 Unit & Special Converters
* **Physical Conversions**: Length, Area, Volume, Mass, Speed, Temperature, Data Storage.
* **Date & Age Tools**: Exact age calculation in years/months/days and duration differences between two calendar dates.
* **Numeral Systems**: Base conversion across Binary (BIN), Octal (OCT), Decimal (DEC), and Hexadecimal (HEX).

---

## 🏗️ Architecture & Project Structure

The project strictly follows **Android Modern App Architecture (MVVM + Clean Architecture)** principles.

```text
app/src/main/java/com/example/
├── data/                       # Repositories & Local/Remote Data Sources
│   ├── CurrencyMetadata.kt     # Currency metadata & symbol mappings
│   ├── CurrencyRepository.kt   # Rate fetching & offline fallback caching
│   └── PreferencesRepository.kt# User settings & DataStore persistence
├── domain/                     # Core Business Logic
│   └── ExpressionEvaluator.kt  # Mathematical expression evaluation engine
├── service/                    # Background Services
│   └── FloatingCalculatorService.kt # Floating window overlay service
├── ui/                         # Presentation Layer (Jetpack Compose)
│   ├── calculator/             # Standard, Scientific & Floating UI
│   ├── converters/             # Unit & Special Converter Screens
│   ├── finance/                # Currency, EMI, GST & CAGR Screens
│   ├── splash/                 # Splash screen & launch workflow
│   ├── components/             # Reusable UI components & MiCalc Shell
│   └── theme/                  # Material 3 Design System & Custom Typography
└── MainActivity.kt             # Application entry point & screen navigation
```

---

## 📄 Copyright & License

Copyright © 2026. All Rights Reserved.  
*Confidential and Proprietary. Unauthorized copying, distribution, or usage of this file via any medium is strictly prohibited.*
