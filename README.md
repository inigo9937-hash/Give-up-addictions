# Reborn — Deja las adicciones

> **App de bienestar y recuperación** con arquitectura híbrida: procesamiento local cifrado
> **AES-256** (geovallas, Modo Escudo, calendario de riesgos, biometría, diario, cartas al yo
> futuro, fotos y árbol/frasco/avatar) y sincronización esencial en la nube (comunidad,
> telemedicina, rachas y backup cifrado).

**Reborn** acompaña a quien quiere dejar una adicción —**tabaco, vaping, alcohol u otro
hábito**— con seguimiento diario de progreso, educación sobre el impacto en la salud,
herramientas de prevención de recaídas y una comunidad de apoyo moderada por IA. Toda la
información íntima se guarda **cifrada en el dispositivo**; solo lo esencial (comunidad,
citas, rachas y backups cifrados) viaja a la nube, y siempre bajo control del usuario.

---

## Índice

- [Arquitectura híbrida](#arquitectura-híbrida)
- [Características](#características)
- [Adicciones soportadas](#adicciones-soportadas)
- [Modelo de datos](#modelo-de-datos)
- [Seguridad y privacidad](#seguridad-y-privacidad)
- [Comunidad y moderación con IA](#comunidad-y-moderación-con-ia)
- [Estructura del proyecto](#estructura-del-proyecto)
- [Puesta en marcha](#puesta-en-marcha)
- [Tests](#tests)
- [Stack tecnológico](#stack-tecnológico)

---

## Arquitectura híbrida

```
┌─────────────────────────────┐        ┌──────────────────────────────┐
│  LOCAL (por defecto)        │        │  NUBE (esencial, opcional)   │
│  Room + AES-256 + Keystore  │  ───►  │  Firebase (App Check)        │
│                             │        │                              │
│  · Bóveda: diario, cartas,  │        │  · Comunidad y chat en vivo  │
│    fotos, PIN/biometría     │        │  · Telemedicina (E2EE)       │
│  · Geovallas + Modo Escudo  │        │  · Rachas y ranking          │
│  · Calendario de riesgos    │        │  · Backup cifrado            │
│  · Antojos y consumo        │        │                              │
└─────────────────────────────┘        └──────────────────────────────┘
```

Cada elemento de la interfaz lleva su distintivo **«local»** o **«nube»** para que siempre
sepas dónde vive tu dato. La app funciona sin cuenta («Continuar sin cuenta») y con login
de Google cuando quieres sincronizar.

## Características

### Inicio y progreso

- **Métricas principales**: días limpios, dinero ahorrado, unidades evitadas y mejor racha.
- **Check-in diario** y **registro de consumo** con disparador, nota y efecto en la racha.
- **Compañeros visuales** con tres modos: **Árbol de la Vida** (Semilla → Brote → Árbol
  joven → Árbol maduro según días limpios), **Frasco de cristal** del ahorro y **Avatar
  fisiológico** de recuperación.

### Educación y prevención de recaídas

- **Simulador de consecuencias**: compara «si continúas» frente a «si sigues limpio» en un
  horizonte de meses, incluido el ahorro traducido en compras tangibles.
- **Impacto en órganos**: corazón, hígado y pulmones con vistas de daño, recuperación y
  comparación, según el tipo de adicción.
- **Simulador de una sola recaída**: fases del impacto de «solo una» para un *reality check*.
- **Enfermedades y deterioro**, y **metas de impacto visible**.

### Bóveda privada cifrada 🔒

- **Diario** con estado de ánimo, disparador e intensidad.
- **Cartas al yo futuro** con desbloqueo programado por días.
- **Fotos privadas** copiadas a almacenamiento privado de la app (con borrado seguro).
- **Bloqueo por PIN + biometría** y cifrado local **AES-256** gestionado con Android Keystore.

### Modo Escudo y prevención en el mundo real

- **Geovallas** (*geofencing*) sobre zonas de riesgo con **alertas del Modo Escudo** al
  entrar en ellas.
- **Calendario de riesgos**: analiza eventos próximos (por palabras clave configurables) y
  anticipa situaciones de riesgo.
- **Recordatorios diarios** programables por notificación.

### Comunidad, salud y nube

- **Foro comunitario** con publicaciones de *Apoyo*, *Logros* y *Estrategias*, comentarios y
  **votos de apoyo**.
- **Chat en vivo por canales** — General 24/7, Sin Tabaco, Sin Váper, Sin Alcohol… — con
  retos semanales, votaciones, límite de mensajes y **bot moderador con IA** (ver más abajo).
- **Ranking de rachas** con alias (visibilidad pública opcional) y distintivos.
- **Telemedicina**: citas con especialista y canal de videollamada con **cifrado E2EE**.
- **Backup cifrado en la nube**: los datos se cifran en el dispositivo **antes** de subirse
  (frase de contraseña derivada), y se puede **borrar todo** en cualquier momento.
- **Ayuda en crisis**: barra SOS persistente en el chat con líneas de ayuda (**024 / 112**)
  y flujo de crisis que ofrece Modo Escudo y recursos profesionales.

### General

- **Bilingüe español / inglés** completo (interfaz y comunidad).
- Diseño Material 3 con tipografías propias (Fraunces, Plus Jakarta Sans, JetBrains Mono).
- Recursos gráficos de tienda en `store_assets/` (feature graphic y promo del Modo Escudo).

## Adicciones soportadas

| Tipo | Unidad medida |
|---|---|
| **Tabaco** | Cigarrillos |
| **Vaping** | Caladas / pods |
| **Alcohol** | Bebidas |
| **Otro hábito** | Episodios |

## Modelo de datos

**Local — Room (cifrado con `CryptoVault`)**

| Entidad | Contenido |
|---|---|
| `geofence_zones`, `location_events` | Zonas de riesgo y eventos de entrada |
| `journal_entries`, `future_letters` | Diario y cartas al yo futuro |
| `personal_photos`, `biometric_snapshots` | Fotos privadas y registros de progreso |
| `craving_logs`, `consumption_logs` | Antojos y consumos con disparadores |

**Nube — Cloud Firestore**

| Colección | Contenido |
|---|---|
| `users/{uid}` (+ `backups`, `appointments`, `bot_dms`) | Perfil, backups cifrados, citas de telemedicina y feedback privado del bot |
| `leaderboard/{uid}` | Rachas públicas con alias |
| `community_posts` (+ `comments`, `supports`) | Foro con comentarios y votos de apoyo |
| `channels/{id}` (+ mensajes, polls, rate limits) | Chats en vivo por canal |
| `crisis_events` | Eventos de crisis para revisión y mejora del bot |

## Seguridad y privacidad

- **Cifrado local AES-256** con claves en **Android Keystore** (`CryptoVault`): diario,
  cartas y fotos se cifran al escribirse y solo se descifran en memoria.
- **PIN + biometría** con pantalla de bloqueo al acceder a la bóveda.
- **Backups cifrados extremo a extremo** antes de salir del dispositivo (derivación de clave
  por frase de contraseña + IV aleatorio).
- **Reglas de Firestore** con denegación por defecto, validación estricta de esquemas,
  propiedad estricta por `uid`, inmutabilidad de backups y visibilidad pública opcional del
  ranking. Incluyen **tests de reglas** (`firestore.test.js`).
- **Firebase App Check** (reCAPTCHA + proveedor *debug* para desarrollo).
- **Sin PII en la comunidad**: los canales prohíben emails/teléfonos; el bot los detecta y
  avisa. **Borrado total** de datos en la nube con un botón.

## Comunidad y moderación con IA

El **bot moderador** (Gemini vía Firebase AI Logic, sin API key gracias a App Check):

1. **Pre-filtro local** (`ClientModerationFilter`) para respuestas inmediatas.
2. **Moderación con IA** y salida estructurada (JSON Schema): clasificación, mensaje de
   apoyo y acción sugerida, con modelo de respaldo ante timeouts o errores transitorios.
3. **Detección de crisis** → diálogo de crisis, líneas de ayuda (024/112), sugerencia de
   Modo Escudo y registro privado del evento.
4. **Feedback privado por DM** del bot y **reporte de mensajes** para revisión humana.

## Estructura del proyecto

```
Give-up-addictions/
├── app/
│   ├── build.gradle.kts              # Módulo de la app (SDK 24–36, Compose, Room, Firebase)
│   └── src/
│       ├── main/java/com/example/
│       │   ├── MainActivity.kt       # Entry point + 5 pestañas + bloqueo PIN + onboarding
│       │   ├── local/
│       │   │   ├── CryptoVault.kt    # AES-256 + Android Keystore (local y backups)
│       │   │   ├── LocalDatabase/Entities/Preferences/VaultRepository   # Room offline
│       │   │   └── DeviceIntegrations.kt  # Geovallas, notificaciones, calendario, fotos
│       │   ├── cloud/
│       │   │   ├── CloudRepository.kt / CloudModels.kt   # Firestore (comunidad, chat, telemed)
│       │   │   ├── ChatModeratorAi.kt     # Moderación con Gemini (esquema + fallback)
│       │   │   ├── GoogleAuthHelper.kt / AppCheckConfig.kt / FirestoreErrorHandler.kt
│       │   ├── ui/
│       │   │   ├── RebornViewModel.kt / RebornStrings.kt # MVVM + UI bilingüe ES/EN
│       │   │   ├── screens/          # Home, Vault, Community+Chat+Telemed, Health, Privacy
│       │   │   ├── components/       # Simuladores, órganos, visuales vivos (árbol/frasco/avatar)
│       │   │   └── theme/            # Color, Theme, Type (Material 3)
│       ├── test/                     # Tests unitarios (JUnit, Robolectric)
│       └── androidTest/              # Tests instrumentados (Espresso, Compose UI)
├── firestore.rules                   # Reglas de seguridad de Firestore
├── firestore.test.js                 # Tests de las reglas (emulador)
├── firebase.json / firebase-blueprint.json
├── store_assets/                     # Gráficos para la tienda de apps
├── public/assets/aistudio/           # Assets exportados de AI Studio
├── gradle/libs.versions.toml         # Catálogo de versiones
├── metadata.json                     # Metadatos del proyecto (AI Studio)
├── .env.example
└── build.gradle.kts / settings.gradle.kts
```

## Puesta en marcha

### Requisitos

- **Android Studio** (Hedgehog o superior recomendado) con **JDK 11+**
- Dispositivo o emulador con **Android 7.0 (API 24)** o superior
- Un proyecto de **Firebase** con **Firestore**, **Authentication (Google)**, **App Check**
  y **Firebase AI Logic** habilitados (solo para comunidad/chat; la bóveda local funciona
  sin conexión)

### 1. Clonar el repositorio

```bash
git clone https://github.com/inigo9937-hash/Give-up-addictions.git
cd Give-up-addictions
```

### 2. Configurar Firebase

1. Crea un proyecto en la [consola de Firebase](https://console.firebase.google.com/) y
   añade una app Android.
2. Habilita **Authentication → Google**, **Cloud Firestore**, **App Check** (reCAPTCHA) y
   **Firebase AI Logic** (Gemini para el bot moderador).
3. Coloca tu `google-services.json` en la raíz del módulo `app/`.
4. Despliega las reglas de seguridad:

```bash
firebase deploy --only firestore:rules
```

> No se necesita `GEMINI_API_KEY`: las llamadas a Gemini pasan por Firebase AI Logic con
> App Check (ver `.env.example`).

### 3. Compilar y ejecutar

```bash
./gradlew assembleDebug      # compilar
./gradlew installDebug       # instalar en el dispositivo/emulador
```

> **Nota sobre firmas:** la configuración de *signing* del `build.gradle.kts` está pensada
> para entornos de AI Studio (keystore de subida vía variables de entorno
> `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`). Para desarrollo local basta con la
> variante `debug`, ya configurada.

## Tests

- **Tests de reglas de Firestore** — `firestore.test.js` con
  `@firebase/rules-unit-testing` contra el emulador (puerto `8085`):

  ```bash
  # Terminal 1
  firebase emulators:start --only firestore
  # Terminal 2
  node --test firestore.test.js
  ```

- **Tests unitarios** — JUnit + Robolectric + `kotlinx-coroutines-test`:

  ```bash
  ./gradlew testDebugUnitTest
  ```

- **Tests instrumentados** — Espresso y Compose UI Testing:

  ```bash
  ./gradlew connectedDebugAndroidTest
  ```

## Stack tecnológico

| Capa | Tecnología |
|---|---|
| UI | Jetpack Compose, Material 3 |
| Arquitectura | MVVM, Kotlin Coroutines, Flow/StateFlow |
| Local | Room (KSP), Android Keystore, AES-256, DataStore |
| Dispositivo | Play Services Location (geovallas), Notifications, Calendar, Biometric |
| Nube | Firebase Auth, Firestore, App Check, Firebase AI Logic (Gemini) |
| Imágenes | Coil |
| Build | Gradle (Kotlin DSL), Version Catalog, Secrets Plugin, Google Services Plugin |
| Tests | JUnit, Robolectric, Espresso, Compose UI Test, Firebase Rules Unit Testing |

---

*Reborn — bienestar y recuperación con privacidad primero: tu historia se queda cifrada en
tu dispositivo; solo tú decides qué se comparte.*
