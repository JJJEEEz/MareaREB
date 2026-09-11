# Guía de Contribución / Contributing Guidelines 🌊

*Read this in other languages:* [Español](#versión-en-español) • [English](#english-version)

---

## Versión en Español

¡Gracias por tu interés en contribuir a **Marea REB**! Todo aporte que ayude a mejorar la experiencia, accesibilidad y privacidad de quienes usan esta herramienta es profundamente valorado.

### 📋 Código de Conducta

Nos esforzamos por crear una comunidad segura, empática y respetuosa. Toda interacción en *issues*, debates o revisiones de código debe ser constructiva y considerada con la sensibilidad de los temas de salud mental.

### 🛠️ Cómo Contribuir

#### 1. Reportar Errores (Bugs)
- Antes de crear un reporte, verifica en la pestaña de **Issues** si el problema ya fue informado.
- Si es un error nuevo, abre un issue describiendo:
  - Comportamiento esperado vs comportamiento observado.
  - Pasos detallados para reproducir el fallo.
  - Modelo de dispositivo y versión de Android utilizada.
  - Capturas de pantalla o logs relevantes (asegúrate de difuminar datos personales o de salud).

#### 2. Sugerir Nuevas Funcionalidades
- Abre un issue con la etiqueta `enhancement`.
- Describe el caso de uso y por qué beneficiaría a personas que llevan seguimiento de su tratamiento o estado de ánimo.

#### 3. Enviar un Pull Request (PR)
1. Haz un **Fork** de este repositorio en tu cuenta de GitHub.
2. Clona tu fork localmente:
   ```bash
   git clone https://github.com/tu-usuario/marea-reb.git
   ```
3. Crea una rama descriptiva para tu cambio:
   ```bash
   git checkout -b feature/nueva-funcionalidad
   # o
   git checkout -b fix/correccion-error
   ```
4. Realiza tus cambios asegurándote de seguir las directrices de código.
5. Verifica que el proyecto compile sin errores y que las pruebas pasen:
   ```bash
   ./gradlew test
   ./gradlew assembleDebug
   ```
6. Haz commit de tus cambios con mensajes claros:
   ```bash
   git commit -m "feat: agregar selector de recordatorios en medicamentos"
   ```
7. Envía tu rama a tu fork:
   ```bash
   git push origin feature/nueva-funcionalidad
   ```
8. Abre un **Pull Request** hacia la rama `main` del repositorio principal describiendo tus modificaciones.

### 🎨 Directrices de Estilo y Código

- **Arquitectura**: Mantener el patrón MVVM y la filosofía *offline-first*. La aplicación debe funcionar fluidamente aun sin conexión a internet.
- **Compose y UI**:
  - Respetar los lineamientos de Material Design 3.
  - Mantener paletas de colores suaves, accesibles y con contraste adecuado para evitar fatiga visual o sobreestimulación sensorial.
- **Sensibilidad y Privacidad**:
  - Nunca agregues analíticas de terceros ni rastreadores.
  - No registres información médica sensible en logs de producción (`Log.d` o `Log.e`).
  - Asegúrate de que todas las tablas y endpoints en Supabase mantengan activas las políticas RLS (`auth.uid() = user_id`).

---

## English Version

Thank you for your interest in contributing to **Marea REB**! Any contribution that enhances the user experience, accessibility, and privacy of those who rely on this tool is deeply appreciated.

### 📋 Code of Conduct

We are committed to fostering a safe, empathetic, and respectful community. All interactions across issues, discussions, and code reviews should remain constructive and mindful of the sensitivity surrounding mental health.

### 🛠️ How to Contribute

#### 1. Reporting Bugs
- Before submitting a bug report, check existing **Issues** to see if it has already been reported.
- If it is a new issue, open a report detailing:
  - Expected behavior vs actual observed behavior.
  - Clear, step-by-step reproduction instructions.
  - Device model and Android OS version.
  - Relevant screenshots or logs (ensure personal and medical data is blurred/redacted).

#### 2. Suggesting New Features
- Open an issue labeled `enhancement`.
- Describe the use case and how it assists individuals tracking their mood or psychiatric treatment.

#### 3. Submitting a Pull Request (PR)
1. **Fork** this repository to your GitHub account.
2. Clone your fork locally:
   ```bash
   git clone https://github.com/your-username/marea-reb.git
   ```
3. Create a descriptive branch:
   ```bash
   git checkout -b feature/new-feature-name
   # or
   git checkout -b fix/bug-fix-name
   ```
4. Make your changes following the architectural patterns.
5. Verify that the project builds cleanly without errors:
   ```bash
   ./gradlew test
   ./gradlew assembleDebug
   ```
6. Commit your changes with clear, descriptive commit messages:
   ```bash
   git commit -m "feat: add reminder selector for medications"
   ```
7. Push the branch to your fork:
   ```bash
   git push origin feature/new-feature-name
   ```
8. Open a **Pull Request** against the `main` branch describing your proposed changes.

### 🎨 Style and Code Guidelines

- **Architecture**: Adhere to MVVM architecture and offline-first principles. The application must remain fully functional offline.
- **Compose & UI**:
  - Adhere to Material Design 3 guidelines.
  - Use soothing, high-contrast, and accessible palettes to prevent sensory overstimulation or eye fatigue.
- **Sensitivity & Data Privacy**:
  - Never add third-party trackers or marketing telemetry.
  - Never log sensitive medical details to production logs (`Log.d` or `Log.e`).
  - Ensure all Supabase tables and endpoints strictly maintain active Row Level Security (RLS) policies (`auth.uid() = user_id`).
