# Mama Care — Android 1.1.0

Educational maternal-care Android application with an offline WebView, Arabic (RTL) and English (LTR), pink theme and the supplied university logo. Use fictional data only. Not a clinically validated partogram or a substitute for medical care.

## Build
Push the project files to the `main` branch of a GitHub repository. The workflow `.github/workflows/build-apk.yml` can also be started manually from Actions. Download `MamaCare-APK` from the successful run's Artifacts and extract `MamaCare.apk`. This is a debug-signed build; updates require the same signing key as the installed version. Export a JSON backup before uninstalling or replacing any build.

The package identifier and local storage key are unchanged. Language preference is saved on-device. Switching languages reloads the interface; unsaved form inputs are discarded after confirmation. User-entered text is not translated. The supplied university emblem retains its original colors.

## Local validation
JavaScript syntax checked with Node.js. Chromium tests with simulated local storage and native reload bridge covered Arabic/English layout, creation of a demo case, data preservation across language reload, new readings, partogram labels, pregnancy calculator and trimester navigation. The Android build and installation have not been tested here.
