# 🌊 Marea REB - Registro y Acompañamiento en Salud Mental

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0+-7F52FF.svg?style=flat&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Android](https://img.shields.io/badge/Android-Min%20SDK%2031%20(Android%2012+)-3DDC84.svg?style=flat&logo=android&logoColor=white)](https://developer.android.com)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg?style=flat&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Supabase](https://img.shields.io/badge/Supabase-Backend%20%26%20RLS-3ECF8E.svg?style=flat&logo=supabase&logoColor=white)](https://supabase.com)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

*Read this in other languages:* [Español](#versión-en-español) • [English](#english-version)

---

## Versión en Español

**Marea REB** es una aplicación móvil Android de código abierto, privada y con arquitectura *offline-first*, diseñada para el acompañamiento diario y clínico de personas con trastorno bipolar, ciclotimia, depresión u otras condiciones del espectro del estado de ánimo, así como para sus seres queridos y profesionales de la salud.

---

## 💙 El Porqué de Marea REB: Historia e Inspiración

Este proyecto nació con un propósito profundamente humano: **el amor y el deseo de acompañar a mi novia en su camino de cuidado de la salud mental**.

En la práctica psiquiátrica y psicoterapéutica cotidiana, algunos especialistas suelen entregar a los pacientes un formato en papel conocido como **"Registro Diario del Estado de Ánimo" (Life Chart)** —representado en el archivo clínico de referencia [`registro_Animo.pdf`](registro_Animo.pdf)—. En dicha hoja mensual, la persona debe colorear cuadrículas para plasmar sus estados anímicos (manía, depresión o estabilidad), anotar las horas de descanso, los cambios de marea emocional, los medicamentos prescritos, el período menstrual y el peso corporal.

Sin embargo, llevar una hoja de papel todos los días en la vida real tiene grandes retos: se arruga, se olvida en casa, no avisa cuándo tomar medicamentos y resulta difícil de mantener en momentos de bajo ánimo o crisis.

**Marea REB transforma ese instrumento clínico en una experiencia digital cálida, respetuosa y libre de fricción:**
- Digitaliza con precisión clínica cada sección de la hoja `registro_Animo.pdf`.
- Se adapta a la realidad farmacológica psiquiátrica (fracciones de pastillas como ¼ o ½).
- Funciona 100% sin conexión para estar disponible en cualquier momento.
- A fin de mes, **reconstruye fielmente la cuadrícula clínica mensual en un documento PDF exportable**, listo para enviárselo al psiquiatra o imprimirlo antes de la consulta.

---

## ✨ Características Principales

### 📅 1. Registro Diario del Estado de Ánimo
- **Escala Clínica Estandarizada**: Clasificación de 9 niveles de ánimo (Manía Severa, Marcada, Moderada, Leve/Hipomanía, Estable, Depresión Leve, Moderada, Marcada, Severa) con distintivo de manía irritable/mixta.
- **Horas de Sueño**: Monitorización del descanso diario, fundamental en la estabilidad anímica.
- **Fluctuaciones ("Olas de Marea")**: Contador rápido de oscilaciones emocionales en el transcurso del día con controles táctiles de suma y resta (+1 / -1).
- **Salud Física y Ciclo**: Registro de peso corporal (kg) y control del período menstrual.
- **Notas del Día**: Espacio libre y reflexivo para anotar pensamientos, eventos relevantes o agradecimientos.
- **Navegación Flexible**: Cambio de día con flechas y selector con modal de calendario interactivo para viajar a cualquier fecha anterior.

### 💊 2. Control Integral de Medicamentos Psiquiátricos
- **Soporte de Fracciones Reales**: Admite tomas en fracciones comunes en psiquiatría (`¼`, `½`, `¾`, `1`, `1½`, `2` pastillas) tanto en configuración como en registro diario.
- **Selector de Unidades**: Menú desplegable para especificar dosis en `mg`, `mcg`, `ml`, `gotas`, `g`, `UI`, `comprimido(s)` o unidad personalizada (`Otro`).
- **Contador Diario de Tomas**: Botones de incremento, decremento y selector numérico con meta diaria calculada por frecuencia horaria.
- **Control de Tratamientos**: Duración en días, cálculo de días restantes y opción de suspender o reactivar medicamentos.

### 🛡️ 3. Plan de Seguridad y Botón SOS
- Identificación de señales de alerta tempranas ante posibles crisis.
- Estrategias de afrontamiento y distracciones saludables.
- Recordatorio de razones para vivir.
- Red de contactos de emergencia con llamada o mensaje directo.
- Widget SOS para la pantalla de inicio del teléfono.

### 📊 4. Panel de Control y Analítica
- Porcentaje de adherencia al tratamiento farmacológico del mes.
- Estado de ánimo predominante en el período analizado.
- Total acumulado de fluctuaciones y promedio de horas de sueño.

### 📄 5. Exportación de Reportes Clínicos en PDF
- Genera un reporte mensual en formato tabla médica, visualmente claro y delineado.
- Incluye datos del paciente, médico, terapeuta, gráfica diaria de ánimo, horas de sueño y tabla de tomas de medicamentos en fracciones tipográficas.
- Listo para compartir por WhatsApp, correo o imprimir para la consulta psiquiátrica.

---

## 🛠️ Tecnologías y Arquitectura

- **Lenguaje**: Kotlin moderno con Coroutines y Flow.
- **Interfaz Gráfica**: 100% Jetpack Compose con directrices de diseño Google Material 3.
- **Widgets**: Jetpack Glance (Compose para AppWidgets de Android).
- **Base de Datos Local**: SQLite con **Room** (`@Upsert`, TypeConverters, migraciones automáticas).
- **Backend y Sincronización**: **Supabase** (Autenticación OAuth/Email, PostgREST y Row Level Security activa).
- **Exportación Documental**: Android Native Canvas Graphics para renderizado de documentos PDF vectoriales.
- **Arquitectura**: MVVM (Model-View-ViewModel) + Repository Pattern + Offline-First (la aplicación funciona perfectamente sin internet y sincroniza cambios al conectarse).

---

## 🚀 Guía de Instalación y Configuración

### Prerrequisitos
- [Android Studio Ladybug (o superior)](https://developer.android.com/studio).
- JDK 17 o 21.
- Una cuenta gratuita en [Supabase](https://supabase.com).

### Paso 1: Clonar el repositorio
```bash
git clone https://github.com/tu-usuario/marea-reb.git
cd marea-reb
```

### Paso 2: Configurar Supabase
1. Ingresa a [Supabase](https://supabase.com) y crea un proyecto nuevo.
2. En el menú lateral izquierdo, entra al **SQL Editor**.
3. Abre el archivo [`supabase_setup.sql`](supabase_setup.sql) de este repositorio, copia su contenido, pégalo en el editor de Supabase y haz clic en **Run**.
4. *(Opcional)* En **Authentication ➔ Providers**, puedes activar Google OAuth o permitir inicio de sesión por Email/Contraseña.

### Paso 3: Configurar Credenciales Locales
1. En la raíz del proyecto, copia el archivo de plantilla:
   - En Windows (PowerShell):
     ```powershell
     Copy-Item local.properties.example local.properties
     ```
   - En Linux / macOS:
     ```bash
     cp local.properties.example local.properties
     ```
2. Abre `local.properties` e introduce tu URL y clave anónima de Supabase (las encuentras en Supabase ➔ **Project Settings ➔ API**):
   ```properties
   SUPABASE_URL=https://tu-proyecto.supabase.co
   SUPABASE_KEY=tu-clave-anonima-aqui
   ```
   > ⚠️ **Importante**: `local.properties` está en `.gitignore` para garantizar que tus credenciales privadas **nunca** se suban a GitHub.

### Paso 4: Compilar y Ejecutar
1. Abre el proyecto en Android Studio.
2. Espera a que Gradle sincronice las dependencias (**Sync Project with Gradle Files**).
3. Conecta tu dispositivo Android físico (Android 12+) o un emulador y dale a **Run 'app'**.

---

## 🔒 Privacidad y Seguridad

La salud mental es un aspecto íntimo y sensible. Marea REB está construida bajo los siguientes principios:
- **Tus datos son tuyos**: La app guarda todo localmente en la base de datos de tu teléfono (Room).
- **Cero telemetría invasiva**: No hay rastreadores publicitarios ni analíticas de terceros.
- **Row Level Security (RLS)**: En Supabase, cada registro está protegido por políticas a nivel de fila (`auth.uid() = user_id`), haciendo imposible que otro usuario pueda leer o escribir tus registros.

---

## 🤝 Contribuciones

¡Las contribuciones de la comunidad son bienvenidas! Si deseas proponer una mejora, corregir un error o traducir la aplicación:
1. Revisa nuestra [Guía de Contribución](CONTRIBUTING.md).
2. Abre un *Issue* para conversar sobre la idea.
3. Haz un *Fork* del repositorio, crea una rama con tu cambio y envía un *Pull Request*.

---

## 📜 Licencia

Este proyecto está bajo la Licencia **MIT**. Consulta el archivo [LICENSE](LICENSE) para más detalles.

---

## English Version

**Marea REB** is an open-source, private, offline-first Android mobile application designed for daily and clinical accompaniment of individuals with bipolar disorder, cyclothymia, depression, or other mood spectrum conditions, as well as for their loved ones and healthcare professionals.

### 💙 The Story Behind Marea REB: Motivation and Purpose

This project was born out of a deeply personal and human purpose: **love and the desire to support my girlfriend on her mental health journey**.

In daily psychiatric and psychotherapeutic practice, specialists often provide patients with a clinical paper chart known as the **"Daily Mood Life Chart"** —represented in the reference clinical document [`registro_Animo.pdf`](registro_Animo.pdf)—. On this monthly sheet, patients color in grids to record their mood states (mania, depression, or stability), sleep hours, emotional fluctuation waves, prescribed medications, menstrual cycle, and body weight.

However, carrying a paper chart every single day presents significant challenges: it gets crumpled, forgotten at home, does not remind you to take medication, and is difficult to maintain during low-energy days or crises.

**Marea REB translates this clinical tool into a warm, respectful, and frictionless digital experience:**
- Faithfully digitizes every clinical parameter from `registro_Animo.pdf`.
- Tailored to real psychiatric pharmacology (fractional tablet dosages such as ¼ or ½).
- Works 100% offline so it is always available anytime, anywhere.
- At the end of the month, **it reconstructs the monthly clinical grid into an exportable PDF document**, ready to print or send to your psychiatrist before your appointment.

### ✨ Key Features

#### 📅 1. Daily Mood Tracking
- **Standardized Clinical Scale**: 9-level mood classification (Severe Mania, Marked Mania, Moderate Mania, Mild/Hypomania, Stable Euthymia, Mild Depression, Moderate Depression, Marked Depression, Severe Depression) with an irritable/mixed mania toggle.
- **Sleep Duration**: Daily rest tracking, an essential pillar of mood stability.
- **Emotional Fluctuations ("Tidal Waves")**: Quick counter for mood shifts throughout the day with intuitive increment/decrement buttons (+1 / -1).
- **Physical Health & Menstrual Cycle**: Body weight tracking (kg) and menstrual cycle logging.
- **Daily Notes & Journaling**: Free reflective space to record feelings, significant events, or gratitude.
- **Flexible Navigation**: Rapid day-by-day navigation with arrow controls and a full interactive calendar date picker modal to jump to any past date.

#### 💊 2. Comprehensive Psychiatric Medication Management
- **Fractional Pill Dosage Support**: Supports real psychiatric dosages (`¼`, `½`, `¾`, `1`, `1½`, `2` pills) across both configuration and daily logging.
- **Unit Selector**: Dropdown to specify doses in `mg`, `mcg`, `ml`, `drops`, `g`, `IU`, `tablet(s)` or a custom unit (`Other`).
- **Daily Dose Counter**: Easy increment/decrement and direct fraction selector with target daily intake automatically calculated by hourly frequency.
- **Treatment Duration**: Duration in days, remaining days calculation, and quick options to pause or resume treatments.

#### 🛡️ 3. Safety Plan & SOS Widget
- Early warning signs detection for crisis prevention.
- Healthy coping strategies and distraction activities.
- Personal reasons for living reminders.
- Emergency support contacts with direct calling capability.
- SOS Home Screen Widget for immediate emotional grounding and safety plan access.

#### 📊 4. Insights & Analytics Dashboard
- Monthly medication adherence percentage.
- Predominant mood distribution across the analyzed period.
- Total accumulated mood fluctuations and average sleep duration.

#### 📄 5. Clinical PDF Report Export
- Generates a clinical monthly grid report with clean medical typography and precise layout.
- Includes patient, doctor, and therapist information, daily mood graphs, sleep hours, and medication intake tables in fractional typography.
- Ready to share via WhatsApp, email, or print for psychiatric consultations.

### 🛠️ Tech Stack & Architecture

- **Language**: Modern Kotlin with Coroutines and StateFlow.
- **User Interface**: 100% Jetpack Compose following Google Material Design 3 guidelines.
- **Home Widgets**: Jetpack Glance (Declarative Compose for Android AppWidgets).
- **Local Database**: SQLite with **Room Database** (`@Upsert`, TypeConverters, automatic migrations).
- **Backend & Cloud Sync**: **Supabase** (OAuth/Email Authentication, PostgREST API, and active Row Level Security).
- **Document Generation**: Android Native Canvas Graphics for vector PDF rendering.
- **Architecture**: MVVM (Model-View-ViewModel) + Repository Pattern + Offline-First (the app functions completely without internet and synchronizes changes when connected).

### 🚀 Getting Started & Setup Guide

#### Prerequisites
- [Android Studio Ladybug (or newer)](https://developer.android.com/studio).
- JDK 17 or 21.
- A free account on [Supabase](https://supabase.com).

#### Step 1: Clone the Repository
```bash
git clone https://github.com/your-username/marea-reb.git
cd marea-reb
```

#### Step 2: Configure Supabase
1. Log into [Supabase](https://supabase.com) and create a new project.
2. In the left navigation menu, open the **SQL Editor**.
3. Open the [`supabase_setup.sql`](supabase_setup.sql) file from this repository, copy its content, paste it into the Supabase editor, and click **Run**.
4. *(Optional)* Under **Authentication ➔ Providers**, enable Google OAuth or Email/Password login.

#### Step 3: Configure Local Credentials
1. In the project root, copy the template file:
   - On Windows (PowerShell):
     ```powershell
     Copy-Item local.properties.example local.properties
     ```
   - On Linux / macOS:
     ```bash
     cp local.properties.example local.properties
     ```
2. Open `local.properties` and add your Supabase URL and anonymous key (found in Supabase ➔ **Project Settings ➔ API**):
   ```properties
   SUPABASE_URL=https://your-project.supabase.co
   SUPABASE_KEY=your-anon-key-here
   ```
   > ⚠️ **Important**: `local.properties` is listed in `.gitignore` to guarantee that your private API credentials are **never** committed to GitHub.

#### Step 4: Build and Run
1. Open the project in Android Studio.
2. Allow Gradle to synchronize dependencies (**Sync Project with Gradle Files**).
3. Connect an Android device (Android 12+) or start an emulator, then click **Run 'app'**.

### 🔒 Privacy and Security

Mental health data is private, intimate, and sensitive. Marea REB is built on the following core principles:
- **Your data belongs to you**: Everything is stored locally in your phone's database (Room).
- **Zero intrusive telemetry**: No advertising trackers or third-party analytics.
- **Row Level Security (RLS)**: In Supabase, every database row is protected by security policies (`auth.uid() = user_id`), ensuring that no other user can read or write your records.

### 🤝 Contributing

Community contributions are warmly welcome! If you would like to suggest an improvement, report a bug, or help translate the application:
1. Review our [Contribution Guidelines](CONTRIBUTING.md).
2. Open an *Issue* to discuss your idea.
3. *Fork* the repository, create a branch with your changes, and submit a *Pull Request*.

### 📜 License

This project is licensed under the **MIT License**. See the [LICENSE](LICENSE) file for more details.
