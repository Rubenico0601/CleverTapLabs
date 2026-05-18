> **Showcase:** A complete, runnable Android sample for this guide lives at **[github.com/Rubenico0601/CleverTapLabs](https://github.com/Rubenico0601/CleverTapLabs)** — clone it, plug in your CleverTap account ID/token, and switch launcher icons live from the PE dashboard.

## **Use cases**

- Brands can refresh their app identity for **seasonal moments, regional festivals, partner co-branding, or limited-time campaigns** — without shipping a Play Store update.
- Brands can run **A/B experiments on launcher branding** to measure recall and engagement impact across user segments.
- Brands can let end users **choose their preferred icon/label variant** from in-app settings for better personalisation and brand affinity.

## **Benefits**

- Helps brands stay **culturally relevant** by switching to festival or event-themed branding from the CleverTap dashboard at the exact moment users care.
- Helps brands **re-engage dormant users** with a refreshed home-screen presence, increasing app open rates without any new code release.
- Allows brands to **A/B test different brand expressions** across cohorts in near-real-time and roll forward or back without app store cycles.

**(Dynamic Launcher Icon + App Label using `activity-alias` + CleverTap PE Variables)**

> **Reference implementation:** [github.com/Rubenico0601/CleverTapLabs](https://github.com/Rubenico0601/CleverTapLabs) — the complete working Android project that this guide is built from. All code snippets, manifest entries, and resource names below are taken verbatim from this repo.

---

## **Overview**

This implementation enables Android apps to switch their **launcher icon** and **app name (label)** remotely from the CleverTap Product Experiences dashboard. It works by:

- **Pre-bundling** every icon/label variant inside the APK as `<activity-alias>` declarations.
- Driving the active variant through a single **CleverTap PE string variable** (`CTLabs.icon_variant`).
- Using **`PackageManager.setComponentEnabledSetting()`** to flip the active alias at runtime.
- Applying the flip **only when the app moves to background**, so the user's task is never killed mid-session.

---

## **Prerequisites**

- **CleverTap Android SDK** with Product Experiences (Variables) support — **v5.0 or later**. Tested on **v7.7.1**.
- **Product Experiences enabled** on the CleverTap account.
- **`minSdk` 24 or higher**.
- One **source PNG per variant** (1024x1024, centered subject, ~20% padding) ready for import.

---

## **Adapt to your project**

The steps below use names from the reference implementation (`CleverTapLab2`). Replace the following placeholders with values that fit your project:

| Placeholder used in this doc | What to replace it with |
|---|---|
| `com.example.clevertaplab` | Your app's package name |
| `.MainActivity` | The activity you want every launcher icon to open |
| `CTLabs.icon_variant` | Your preferred PE variable name (any string; short and grouped by a `.` prefix is recommended) |
| `default`, `halloween`, `diwali`, `christmas` | Your variant keys — the values you will type into the dashboard |
| `IconAliasDefault`, `IconAliasHalloween`, … | Your activity-alias class names. Convention: `IconAlias<VariantName>` |
| `ic_launcher_halloween`, `ic_launcher_diwali`, … | Your mipmap resource names. Convention: `ic_launcher_<variant>` |
| `app_name_halloween`, `app_name_diwali`, … | Your label string resource names |
| `Spooky Lab`, `Diwali Lab`, `Festive Lab` | The user-facing app names shown under each icon |

> **Important:** the variant keys (dashboard values), alias names, mipmap names, and string names must match each other exactly — the `LauncherIconManager.aliasByVariant` map is the **single source of truth** that ties them together.

---

## **Step 1 — Bundle Icon Assets via Image Asset Wizard**

**In Android Studio:**
Right-click `app/src/main/res` → **New** → **Image Asset**.

**For each variant, run the wizard with these exact names:**

- `ic_launcher_halloween`
- `ic_launcher_diwali`
- `ic_launcher_christmas`

**Configure:**

- **Icon Type:** Launcher Icons (Adaptive and Legacy)
- **Foreground Layer:** source PNG, scaled inside the safe-zone circle
- **Background Layer:** solid color matching the dominant tone of the image

The wizard automatically generates **all five density variants** plus the **adaptive-icon XML** in `mipmap-anydpi-v26/`.

---

## **Step 2 — Add Label Strings**

Edit `app/src/main/res/values/strings.xml`:

```xml
<resources>
    <string name="app_name">CleverTapLab</string>
    <string name="app_name_halloween">Spooky Lab</string>
    <string name="app_name_diwali">Diwali Lab</string>
    <string name="app_name_christmas">Festive Lab</string>
</resources>
```

> **Tip:** keep labels **≤ 12 characters** to avoid launcher truncation.

---

## **Step 3 — AndroidManifest.xml Configuration**

**Two changes are required:**

- **Remove** the LAUNCHER intent-filter from `MainActivity`.
- **Add** one `<activity-alias>` per variant inside the `<application>` block.

```xml
<activity
    android:name=".MainActivity"
    android:exported="true" />

<activity-alias
    android:name=".IconAliasDefault"
    android:enabled="true"
    android:exported="true"
    android:icon="@mipmap/ic_launcher"
    android:roundIcon="@mipmap/ic_launcher_round"
    android:label="@string/app_name"
    android:targetActivity=".MainActivity">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity-alias>

<activity-alias
    android:name=".IconAliasHalloween"
    android:enabled="false"
    android:exported="true"
    android:icon="@mipmap/ic_launcher_halloween"
    android:roundIcon="@mipmap/ic_launcher_halloween_round"
    android:label="@string/app_name_halloween"
    android:targetActivity=".MainActivity">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity-alias>

<activity-alias
    android:name=".IconAliasDiwali"
    android:enabled="false"
    android:exported="true"
    android:icon="@mipmap/ic_launcher_diwali"
    android:roundIcon="@mipmap/ic_launcher_diwali_round"
    android:label="@string/app_name_diwali"
    android:targetActivity=".MainActivity">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity-alias>

<activity-alias
    android:name=".IconAliasChristmas"
    android:enabled="false"
    android:exported="true"
    android:icon="@mipmap/ic_launcher_christmas"
    android:roundIcon="@mipmap/ic_launcher_christmas_round"
    android:label="@string/app_name_christmas"
    android:targetActivity=".MainActivity">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity-alias>
```

**Rules to follow:**

- **Exactly one** alias must be `android:enabled="true"` at install time.
- **All aliases** must share the same `targetActivity`.
- **Every alias** must have the LAUNCHER intent-filter, otherwise it will not show on the home screen when enabled.

---

## **Step 4 — Gradle Dependency**

Add to `app/build.gradle`:

```groovy
implementation 'androidx.lifecycle:lifecycle-process:2.7.0'
```

This provides **`ProcessLifecycleOwner`** for detecting app background state.

---

## **Step 5 — LauncherIconManager Implementation**

Create `app/src/main/java/com/example/clevertaplab/LauncherIconManager.java`:

```java
package com.example.clevertaplab;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.variables.Var;
import com.clevertap.android.sdk.variables.callbacks.VariableCallback;

import java.util.LinkedHashMap;
import java.util.Map;

public class LauncherIconManager {

    private static final String TAG = "CT_ICON";
    private static final String VARIABLE_NAME = "CTLabs.icon_variant";
    private static final String DEFAULT_VARIANT = "default";

    private static LauncherIconManager instance;

    private Context appContext;
    private CleverTapAPI cleverTap;
    private Var<String> varIconVariant;

    private final Map<String, String> aliasByVariant = new LinkedHashMap<>();

    private LauncherIconManager() {
        aliasByVariant.put("default",   ".IconAliasDefault");
        aliasByVariant.put("halloween", ".IconAliasHalloween");
        aliasByVariant.put("diwali",    ".IconAliasDiwali");
        aliasByVariant.put("christmas", ".IconAliasChristmas");
    }

    public static synchronized LauncherIconManager getInstance() {
        if (instance == null) instance = new LauncherIconManager();
        return instance;
    }

    public void init(Context context, CleverTapAPI cleverTap) {
        this.appContext = context.getApplicationContext();
        this.cleverTap = cleverTap;
        if (cleverTap == null) return;

        varIconVariant = cleverTap.defineVariable(VARIABLE_NAME, DEFAULT_VARIANT);

        varIconVariant.addValueChangedCallback(new VariableCallback<String>() {
            @Override
            public void onValueChanged(Var<String> variable) {
                Log.d(TAG, "icon_variant received: " + variable.value());
            }
        });

        ProcessLifecycleOwner.get().getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onStop(@NonNull LifecycleOwner owner) {
                applyPendingVariant();
            }
        });
    }

    private void applyPendingVariant() {
        if (appContext == null || varIconVariant == null) return;

        String target = varIconVariant.value();
        if (target == null || target.isEmpty()) target = DEFAULT_VARIANT;
        target = target.toLowerCase();
        if (!aliasByVariant.containsKey(target)) target = DEFAULT_VARIANT;

        String targetAlias = aliasByVariant.get(target);
        String pkg = appContext.getPackageName();
        PackageManager pm = appContext.getPackageManager();

        setComponentState(pm, pkg, targetAlias, true);
        for (String aliasName : aliasByVariant.values()) {
            if (!aliasName.equals(targetAlias)) {
                setComponentState(pm, pkg, aliasName, false);
            }
        }
    }

    private void setComponentState(PackageManager pm, String pkg, String aliasSuffix, boolean enable) {
        ComponentName cn = new ComponentName(pkg, pkg + aliasSuffix);
        int desired = enable
                ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
        if (pm.getComponentEnabledSetting(cn) == desired) return;
        pm.setComponentEnabledSetting(cn, desired, PackageManager.DONT_KILL_APP);
    }
}
```

**Why this design:**

- **Singleton** — only one instance manages state.
- **Pre-flips target first, disables others second** — guarantees at least one launcher entry is always enabled so the app never disappears from the home screen.
- **`DONT_KILL_APP` flag** — prevents Android from killing the process during the alias flip.
- **Flip on `ON_STOP`, not on launch** — flipping mid-session can trigger task-kill on some OEMs (Xiaomi, older Samsung). Backgrounding is the safe moment.

---

## **Step 6 — Wire Into Application Class**

In your `Application` subclass `onCreate()`, **after CleverTap is initialized**:

```java
LauncherIconManager.getInstance().init(getApplicationContext(), cleverTapInstance);
```

---

## **Step 7 — Sync Variable to CleverTap Dashboard**

**Run the app once** and trigger `cleverTap.syncVariables()` (or tap your in-app "Sync Variables" button). The variable will register on the dashboard.

**Dashboard fields:**

| Field | Value |
|---|---|
| Variable name | `CTLabs.icon_variant` |
| Type | `string` |
| Default value | `default` |

**Accepted values** (case-insensitive):

- `default`
- `halloween`
- `diwali`
- `christmas`

> **Note:** any other value falls back to `default` (defensive code in `LauncherIconManager.applyPendingVariant()`).

---

## **Step 8 — Variable Value to Launcher Output Mapping**

| `CTLabs.icon_variant` | Icon | App Label |
|---|---|---|
| `default` | original | **CleverTapLab** |
| `halloween` | pumpkin | **Spooky Lab** |
| `diwali` | diya | **Diwali Lab** |
| `christmas` | ornament | **Festive Lab** |

---

## **Key Notes**

- **`CTLabs.icon_variant`** is the single switch — it controls both icon and label together.
- Variable updates are **queued at runtime** and applied **only when the app goes to background** (`ProcessLifecycleOwner.ON_STOP`).
- A **killed app cannot flip its icon** — the user must launch the app at least once *and then* background it.
- **`DONT_KILL_APP`** flag prevents the user's task from being terminated during the alias flip.
- The **pre-flip-then-disable sequence** guarantees at least one launcher entry is always enabled — the app never disappears from the home screen.
- **Icon and label changes are paired** — adding a new variant requires an app release, since assets must be bundled inside the APK.
- Works on **Android 7.0+ (API 24+)**; adaptive icons supported on **API 26+**.

---

## **Result**

Once implemented correctly, the app will:

- Display the **variant-specific icon** on the home screen.
- Display the **variant-specific app name** below the icon.
- **Switch within 5–10 seconds** of the app being backgrounded after a PE variable change.
- Continue launching `MainActivity` correctly regardless of which icon variant is active.
- Preserve **push and deep link routing** unchanged.
