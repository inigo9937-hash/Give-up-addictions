# Reborn — Recuperación de Adicciones con Arquitectura Híbrida

**Reborn** es una aplicación Android nativa construida con **Kotlin** y **Jetpack Compose (Material 3)** para el acompañamiento diario en la superación de hábitos y adicciones (tabaco, váper, alcohol y otros hábitos).

Combina una **bóveda local cifrada AES-256** (los datos más sensibles nunca salen del dispositivo) con **servicios en la nube mediante seudónimo** en Firebase para comunidad moderada por IA, sincronización de rachas y copias de seguridad cifradas.

---

## Características principales

### 1. Inicio y Seguimiento Diario (100% Local + Sync opcional)
- **Compañero visual en Canvas (60 FPS):** elige entre *Árbol de la Vida*, *Frasco de Ahorro* o *Avatar Fisiológico*, que evolucionan según tus días limpios.
- **Check-in diario único:** registro de día limpio limitado a una vez por día natural para mantener una racha real.
- **Registro y Conteo de Consumo:** seguimiento de consumo diario frente a tu línea base previa, soporte para **Modo reducción** (sin perder racha) o **Reinicio de racha**, y edición de consumo base en cualquier momento.
- **Impulsos y Terapia (NRT):** registro de disparadores (*triggers*), intensidad y estrategias de afrontamiento o recaídas.
- **Prevención proactiva local:** geovallas GPS locales para zonas de riesgo y escáner local de eventos en el calendario sin subir coordenadas ni títulos al servidor.
- **Modo Escudo SOS:** pantalla de emergencia con respiración guiada 4-7-8 y contención rápida ante impulsos agudos.

### 2. Bóveda Privada Cifrada (Solo en dispositivo)
- **Cifrado Android Keystore (AES-256-GCM):** diario emocional, cartas al yo futuro con fecha de desbloqueo y fotos privadas seleccionadas con **Android Photo Picker** (sin permisos amplios de almacenamiento).
- **Seguridad adicional:** bloqueo opcional por **PIN (SHA-256)** y **biometría del dispositivo (`BiometricPrompt`)**.

### 3. Salud y Simuladores de Impacto
- **Impacto anatómico y enfermedades asociadas:** evolución del deterioro progresivo en etapas (*Temprano*, *Crónico*, *Grave*) y capacidad de regeneración al dejar el hábito.
- **Simulador visual de riesgo ocular (Tabaco):** simulación interactiva de visión distorsionada/borrosa por degeneración macular y cataratas frente a visión recuperada.
- **Simulador económico y de envejecimiento:** proyección financiera a 1–10 años (con interés compuesto), impacto visible a 1, 3 y 5 años, metas reales de ahorro y simulador *"¿y si caigo solo una vez?"*.
- **Patrones y biometría local:** registro manual de pulso, HRV, estrés y sueño.

### 4. Tribu 24/7, Bot Moderador IA y Crisis
- **Chat Global por canales:** salas dedicadas para *General 24/7*, *Sin Tabaco*, *Sin Váper*, *Sin Alcohol*, *Otros Hábitos* y **Sala Joven** aislada cuando está activo el **Modo Adolescente** (protegido por PIN parental).
- **Moderación multicapa con IA (`Firebase AI Logic`):** filtro local inmediato de datos personales (PII) y crisis, y revisión por Bot Moderador con sugerencias privadas constructivas, retos semanales, encuestas y protección *tap-to-reveal* ante recaídas.
- **Protocolo de Crisis:** acceso directo mediante marcador telefónico (`024`, `112`, `900 101 010`) y activación en un toque del Modo Escudo SOS.
- **Foro, Ranking y Agenda de Telemedicina:** publicaciones anónimas por seudónimo, ranking comunitario, agenda de consultas y prueba previa local de cámara/micrófono con CameraX.

### 5. Privacidad, Backup y Derecho al Olvido
- **Modo local sin cuenta** o acceso opcional con **Google Sign-In (`Credential Manager`)**.
- **Backups cifrados en cliente:** cifrado **PBKDF2WithHmacSHA256 + AES-256-GCM** con clave personal del usuario y restauración directa desde la app.
- **Derecho al olvido:** borrado irreversible de todos los datos locales (Room, DataStore, archivos) y documentos en Firestore desde la app.
- **Multiidioma y temas:** Español / Inglés y tema Claro / Oscuro / Sistema.

---

## Stack tecnológico

- **Lenguaje y UI:** Kotlin, Jetpack Compose (BOM `2024.09.00`), Material Design 3, diseño adaptativo (`NavigationBar` / `NavigationRail`).
- **Arquitectura:** MVVM con `StateFlow`, `ViewModel` y repositorios separados (`LocalVaultRepository` / `CloudRepository`).
- **Persistencia local:** Room (`2.7.0` con migraciones), DataStore Preferences (`1.1.7`), Android Keystore (`AES/GCM/NoPadding`).
- **Backend y Nube:** Firebase Authentication, Cloud Firestore, Firebase AI Logic (`Firebase.ai`), Firebase App Check (`Play / reCAPTCHA` en release y `DebugAppCheckProvider` en debug).
- **Hardware e integraciones:** Google Play Services Location (Geofencing), CameraX (`1.5.0`), Coil (`2.7.0`), Android Photo Picker, Calendar Provider.
- **Pruebas:** JUnit, Robolectric y suite de tests de reglas de seguridad de Firestore (`firestore.test.js`).

---

## Estructura principal del proyecto

```text
├── app/
│   ├── build.gradle.kts              # Configuración Android (minSdk 24, targetSdk 36)
│   ├── proguard-rules.pro            # Reglas R8/ProGuard para modelos Firestore y Room
│   └── src/main/java/com/example/
│       ├── MainActivity.kt           # Punto de entrada, navegación adaptativa y ciclo de vida
│       ├── cloud/                    # Firestore, Auth, App Check y Bot Moderador IA
│       ├── local/                    # Room, DataStore, CryptoVault AES-256 y sensores locales
│       └── ui/                       # ViewModel, tema, cadenas ES/EN, pantallas y componentes
├── firestore.rules                   # Reglas de seguridad zero-trust en Firestore
├── firestore.test.js                 # Pruebas automatizadas de reglas con emulador
├── firebase-blueprint.json           # Esquema de colecciones de Firestore
└── gradle/libs.versions.toml         # Catálogo centralizado de dependencias
Requisitos y configuración
Android Studio reciente con JDK 11+ y Android SDK 36.
Proyecto Firebase configurado con app/google-services.json, Firestore, Authentication (Google Sign-In), Firebase AI Logic y App Check.
No se almacenan claves secretas en el código fuente (consulta .env.example).
Comandos útiles
Bash
# Compilar APK de depuración
./gradlew assembleDebug

# Ejecutar pruebas unitarias y Robolectric
./gradlew :app:testDebugUnitTest

# Ejecutar pruebas de reglas de Firestore (con emulador en 127.0.0.1:8085)
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
Aviso legal y de bienestar
Reborn es una herramienta educativa, de seguimiento personal y apoyo entre pares. No realiza diagnósticos médicos ni sustituye atención sanitaria, psicológica o psiquiátrica profesional. En caso de emergencia o crisis, utiliza las líneas oficiales de ayuda (112 o 024 en España) o acude a un centro médico.
