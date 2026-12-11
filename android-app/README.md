# Mobile Application (PMDM)

This module contains the native Android client for VulnFollowUp.

## Requirements (Programación Multimedia y Dispositivos Móviles)
- **Features**:
  - Secure authentication against the backend API.
  - Vulnerability list, filtering, and detailed inspection (CVSS vector, score, severity, references).
  - Quick update actions for `ANALYST` profile (state transition or assignee updates).
- **Network & State Handling**:
  - Clear UI states: loading spinner, error feedback, empty states.
- **Offline Resilience**:
  - Local caching layer using **Room** or **Jetpack DataStore** to enable offline inspection of the latest vulnerability dataset.
- **Testing**:
  - Emulator and physical device testing plan.


## Instrucciones de arranque local (T02)

1. Abrir Android Studio y seleccionar la carpeta `android-app/`.
2. Esperar la sincronización de Gradle (`Gradle Sync`).
3. Seleccionar un emulador Android (API 26+) o dispositivo físico con depuración USB habilitada.
4. Ejecutar con **Run 'app'** (`Shift + F10`).
5. La pantalla inicial es el **login** contra la API (T15).

## Conexión y login (T15)

* Pantalla de login (`ui/LoginScreen.kt`) con estados de carga y error; llama a `POST /api/auth/login` y después a `GET /api/auth/me` con el token (`data/ApiClient.kt`, sin librerías externas).
* **Dirección del backend:** `ApiClient.baseUrl`, por defecto `http://10.0.2.2:8080` (el "localhost" del PC visto desde el emulador). En un móvil físico usa la IP del PC.
* En desarrollo se permite HTTP solo hacia `10.0.2.2` y `localhost` (`res/xml/network_security_config.xml`). Con HTTPS y certificado autofirmado hay que añadirlo ahí.

Si el emulador no puede acceder a `10.0.2.2`, arranca el backend local en HTTP en el puerto 8080 y ejecuta estos comandos desde `android-app`. Usa el `adb` de `platform-tools` del SDK.

```powershell
adb reverse tcp:8080 tcp:8080
.\gradlew.bat "-PuseAdbReverse=true" installDebug
```

ADB pasa las llamadas del `localhost:8080` del emulador al mismo puerto del PC. Al compilar sin esa propiedad, la app vuelve a usar `10.0.2.2`.
* Usuarios de prueba: `admin / Admin123!`, `analyst / Analyst123!`, `viewer / Viewer123!`.
* Prueba: arrancar el backend, abrir la app en el emulador, entrar con cada usuario (muestra usuario y rol) y con una contraseña mala (muestra "Usuario o contraseña incorrectos").

