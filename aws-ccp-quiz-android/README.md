# AWS Certified Cloud Practitioner Quiz (Android)

A native Android app (Kotlin, no third-party UI libraries) for practising the
AWS Certified Cloud Practitioner (CLF-C02) exam.

## Install on your phone

1. Download `release/AWS-CCP-Quiz.apk` to your Android phone (Android 7.0+).
2. Open it. If prompted, allow "Install unknown apps" for your browser/file manager.
3. Launch **AWS CCP Quiz**.

## Features

- **4 practice papers** (203 questions in total, at least 50 each), each following the
  CLF-C02 domain weightings: Cloud Concepts 24%, Security & Compliance 30%,
  Cloud Technology & Services 34%, Billing, Pricing & Support 12%.
- **Full mock exam**: 65 random questions drawn from all papers, weighted like the real exam.
- Single-answer and multiple-response ("Choose TWO") questions.
- Tapping an option immediately highlights it **green (correct)** or **red (incorrect)**,
  reveals the correct answer, and shows a **short explanation for every option**.
- Answer options are shuffled on every attempt.
- Results screen with pass/fail (70%), score per domain, a list of missed questions and a review mode.
- Best score and attempt count saved per paper.

## Build from source

Requires JDK 17+ and the Android SDK (platform 35).

```bash
./gradlew assembleRelease      # APK in app/build/outputs/apk/release/
./gradlew testDebugUnitTest    # Robolectric UI flow tests
python3 tools/validate_questions.py   # checks the question bank
```

The release build is signed with the debug key so it can be side-loaded directly;
use your own keystore before publishing to Google Play.

## Editing questions

Questions live in `app/src/main/assets/set1.json` … `set4.json`:

```json
{"d":"S", "q":"Question text", "o":["A","B","C","D"], "a":[0], "e":["why A","why B","why C","why D"]}
```

`d` is the domain (`C`, `S`, `T`, `B`), `a` holds the indices of correct options
(two or more for "Choose TWO" questions) and `e` has one explanation per option.

These are original practice questions written for study purposes; they are not
official AWS exam questions.
