# SABA Continuidad — Documentación técnica

SABA Continuidad es una aplicación Android para reportar fallas de equipos en estacionamientos. Cada ticket identifica la sede, el equipo afectado, el problema y la persona que lo reportó. Los trabajadores pueden consultar sus propios incidentes y revisar los reportes enviados en la sede seleccionada. El supervisor dispone de un panel con detalle e indicadores por parking.

Esta guía describe la configuración, la ejecución y las pruebas de la aplicación a partir de la versión `90c4331` de la rama `main`.

## 1. Tecnologías y responsabilidades

| Componente | Uso en el proyecto |
|---|---|
| Kotlin y Jetpack Compose | Implementan las pantallas y las interacciones de la app Android. |
| Material 3 | Proporciona los componentes visuales y el esquema de colores de la interfaz. |
| Navigation Compose | Conecta el inicio de sesión, el inicio, los pasos del reporte y las vistas de consulta. |
| ViewModel y StateFlow | Mantienen el estado del formulario y exponen cambios que las pantallas pueden observar. |
| Room | Guarda incidentes en el teléfono, conserva reportes pendientes de envío y almacena la preferencia de apariencia. |
| Supabase Auth | Gestiona la sesión de la aplicación mediante el proveedor Microsoft. |
| PostgreSQL y PostgREST | Almacenan los datos compartidos y permiten que Android consulte tablas e invoque funciones SQL a través de la API de Supabase. |
| JUnit | Ejecuta las pruebas unitarias de las reglas del formulario. |

### ¿Por qué utilizamos Supabase?

Necesitábamos que un ticket registrado desde un teléfono pudiera consultarse desde otra cuenta y otro dispositivo. Room resuelve el almacenamiento local. Supabase proporciona la base compartida, la autenticación y la API que utiliza Android para acceder a los datos.

Elegimos la API REST de Supabase, basada en PostgREST, porque cubría las operaciones del proyecto sin tener que desarrollar y desplegar un servidor de API propio. Por ejemplo, el repositorio de incidentes inserta un ticket en la tabla `incidentes`, mientras que el panel del supervisor llama a funciones SQL que devuelven información por sede.

## 2. Descargar y ejecutar la aplicación

### Requisitos

- Android Studio con el SDK de Android 37 instalado para compilar.
- Un emulador o teléfono con Android API 26 o superior.
- Git para descargar el repositorio.
- Acceso a Internet para descargar las dependencias, iniciar sesión con Microsoft y consultar Supabase.

### Primera ejecución

1. Descarga el proyecto con los siguientes comandos:

   ```powershell
   git clone https://github.com/I-Canales/Saba-continuidad.git
   cd Saba-continuidad
   ```

2. En Android Studio, selecciona **Open** y abre la carpeta que contiene `settings.gradle.kts` y `gradlew.bat`.
3. Espera a que termine la sincronización de Gradle.
4. Selecciona la configuración **app** y un emulador o teléfono.
5. Presiona **Run**.
6. En la pantalla de acceso, inicia sesión con Microsoft. Al completar la autenticación, el navegador debe devolver el control a la app.

Para compilar una versión de desarrollo desde la terminal de Android Studio en Windows, ejecuta este comando desde la raíz:

```powershell
.\gradlew.bat :app:assembleDebug
```

El APK de desarrollo se genera en `app/build/outputs/apk/debug/app-debug.apk`. Este comando permite comprobar la compilación y obtener el APK de depuración.

## 3. Configuración de Supabase y Microsoft

El repositorio ya contiene la URL del proyecto y su clave pública de cliente en [SupabaseClientProvider.kt](app/src/main/java/com/example/sabacontinuidad/data/SupabaseClientProvider.kt). Para trabajar con el entorno existente, basta con abrir el proyecto y usar una cuenta admitida por el proveedor Microsoft.

La configuración siguiente sirve para revisar la integración o reproducirla en otro entorno. Crear un proyecto vacío en Supabase también requiere preparar las tablas, políticas y funciones descritas en esta guía.

### Las dos direcciones del inicio de sesión

| Dónde se configura | Dirección | Para qué sirve |
|---|---|---|
| Microsoft Entra, como URI de redirección web | `https://jgpskxaixuxkblhfzqbs.supabase.co/auth/v1/callback` | Microsoft devuelve el resultado de la autenticación a Supabase. |
| Supabase Auth, en la lista de direcciones de redirección permitidas | `saba://login` | Supabase devuelve el control a SABA Continuidad en el teléfono. |

Si se utiliza otro proyecto de Supabase, la primera dirección debe usar el dominio de ese proyecto.

### Configuración del proveedor

1. En Microsoft Entra, registra la aplicación y agrega la URI de redirección web de Supabase.
2. Obtén el **Application (client) ID** y el **valor** del secreto de cliente.
3. En la configuración de autenticación de Supabase, habilita el proveedor **Azure/Microsoft** e ingresa el identificador y el secreto. Los tipos de cuenta admitidos deben coincidir con la configuración de Entra.
4. Agrega `saba://login` a las direcciones permitidas de Supabase Auth.
5. En Android, verifica que el esquema `saba` y el host `login` coincidan en `SupabaseClientProvider.kt` y en [AndroidManifest.xml](app/src/main/AndroidManifest.xml).

El cliente Android instala los módulos `Auth` y `Postgrest` y configura el flujo de autenticación `PKCE`. [AuthRepository.kt](app/src/main/java/com/example/sabacontinuidad/data/AuthRepository.kt) inicia la sesión con el proveedor `Azure` y solicita los permisos `email` y `profile`. [MainActivity.kt](app/src/main/java/com/example/sabacontinuidad/MainActivity.kt) recibe el enlace de regreso y lo entrega al cliente de Supabase.

La aplicación utiliza la clave **publishable**. El secreto de Microsoft se guarda en la configuración del proveedor en Supabase. Las claves administrativas como `service_role` y `sb_secret` deben permanecer fuera de la app y del repositorio.

## 4. Datos que utiliza la aplicación

| Dato | Dónde se guarda | Uso |
|---|---|---|
| Cuenta autenticada | Supabase Auth | Identificar al usuario activo y asociarlo a los tickets que crea. |
| Estacionamientos | `parkings` en Supabase | Cargar las sedes disponibles. |
| Equipos | `equipos` en Supabase | Buscar el equipo activo que corresponde al código y al parking seleccionados. |
| Parking elegido por el usuario | `usuario_parking_preferencias` en Supabase | Recuperar la selección de sede de esa cuenta. |
| Tickets compartidos | `incidentes` en Supabase | Registrar y consultar los incidentes enviados. |
| Incidentes locales y envíos pendientes | Room, en el dispositivo | Mostrar los datos guardados y conservar reportes creados sin conexión. |
| Preferencia de apariencia | `preferencia_tema` en Room | Recordar el modo de apariencia elegido en el dispositivo. |

Supabase aplica políticas de seguridad por fila, conocidas como **RLS**, a las operaciones remotas. Además, la aplicación filtra los datos para cada pantalla. Por ejemplo, **Incidentes** muestra los tickets del autor conectado y **Resumen** permite consultar los tickets compartidos de la sede elegida. El filtro de una pantalla y el permiso de lectura en la base de datos cumplen funciones distintas.

## 5. Cómo se registra y sincroniza un ticket

1. **Selección.** El trabajador elige un parking y el equipo afectado.
2. **Validación.** El formulario exige un código de equipo de al menos tres caracteres, un problema seleccionado y una descripción de al menos diez caracteres. Los espacios al principio y al final se quitan antes de comprobar la longitud.
3. **Revisión.** El usuario revisa el reporte antes de enviarlo. El borrador se mantiene en `IncidenteViewModel` durante el recorrido entre pantallas.
4. **Identificación.** El repositorio comprueba que haya una sesión activa, toma el identificador del autor y genera un UUID para el ticket.
5. **Con conexión.** El repositorio busca un equipo activo cuyo código y parking coincidan. Obtiene el área del equipo e inserta el incidente con su UUID, sede, equipo, autor, problema y descripción. Supabase asigna la fecha de envío y el estado inicial.
6. **Sin conexión.** La app guarda el reporte en Room con `pendiente = true`. En ese momento el ticket está en el teléfono de su autor.
7. **Sincronización.** Cuando se ejecuta `sincronizar()` con conexión, el repositorio intenta enviar los pendientes del usuario activo. Al completar el envío de un reporte, elimina la entrada pendiente y actualiza la copia local con los datos remotos.

La validación del formulario y la comprobación del equipo ocurren en momentos distintos. Por eso el formulario puede admitir un código con longitud válida y, al enviar, el repositorio puede detectar que ese equipo no está activo en la sede seleccionada.

Implementación principal:

- [IncidenteViewModel.kt](app/src/main/java/com/example/sabacontinuidad/viewmodel/IncidenteViewModel.kt)
- [IncidenteRepository.kt](app/src/main/java/com/example/sabacontinuidad/data/IncidenteRepository.kt)
- [IncidenteDao.kt](app/src/main/java/com/example/sabacontinuidad/data/local/IncidenteDao.kt)
- [AppDatabase.kt](app/src/main/java/com/example/sabacontinuidad/data/local/AppDatabase.kt)

## 6. Qué ve el trabajador y qué ve el supervisor

| Pantalla | Información que muestra |
|---|---|
| Incidentes | Tickets cuyo autor coincide con el usuario conectado. |
| Resumen del parking | Reportes enviados en el parking seleccionado. Un reporte local pendiente solo se muestra a su autor. |
| Panel del supervisor | Sedes devueltas por la consulta de supervisión y acceso al detalle de cada una. |
| Indicadores | Conteos por sede y totales de casos activos, tickets arreglados y mantenimientos del día. |

**Ejemplo.** Si Ignacio envía un ticket del parking Centro, lo encuentra en sus incidentes personales. Si otro trabajador selecciona Centro, puede ver ese reporte en el resumen de la sede. Si cambia al parking Norte, el resumen pasa a mostrar los reportes de Norte.

Al abrir **Resumen**, Android llama a `parkings_panel_supervisor`. Si la consulta finaliza correctamente y devuelve sedes, la app habilita el panel supervisor. Si devuelve una lista vacía, presenta la vista de trabajador. Al seleccionar una sede, consulta `datos_vistas_supervisor` con el identificador `p_sede`. Para cargar los indicadores generales utiliza `indicadores_tickets_supervisor`.

Implementación:

- [AppNavigation.kt](app/src/main/java/com/example/sabacontinuidad/navigation/AppNavigation.kt)
- [ResumenPorRolScreen.kt](app/src/main/java/com/example/sabacontinuidad/ui/supervisor/ResumenPorRolScreen.kt)
- [PantallasSupervisor.kt](app/src/main/java/com/example/sabacontinuidad/ui/supervisor/PantallasSupervisor.kt)

## 7. Pruebas unitarias

La clase [ReporteFormTest.kt](app/src/test/java/com/example/sabacontinuidad/viewmodel/ReporteFormTest.kt) contiene **10 pruebas JUnit**. Verifican la lógica del formulario en la máquina de desarrollo y se pueden ejecutar sin emulador, sin iniciar sesión y sin escribir en Supabase.

| Regla | Casos comprobados |
|---|---|
| Estado general | El formulario inicial es inválido. Un formulario completo con datos válidos es aceptado. |
| Código de equipo | Se rechaza un código compuesto solo por espacios. Se rechazan dos caracteres aunque estén rodeados de espacios. Se aceptan exactamente tres caracteres. |
| Problema | Se rechaza una selección que solo contiene espacios. |
| Descripción | Se rechazan nueve caracteres. Se aceptan exactamente diez. Los espacios externos no convierten nueve caracteres en una descripción válida. |
| Área | El formulario admite el área vacía porque el repositorio obtiene el área real desde el equipo al enviar. |

### Ejecutar desde Android Studio

Abre `ReporteFormTest.kt` dentro de `app/src/test`, presiona el botón de ejecución junto al nombre de la clase y selecciona **Run 'ReporteFormTest'**. El panel **Run** muestra el resultado de cada método. La ejecución documentada en la presentación obtuvo **10 de 10 pruebas aprobadas**.

### Ejecutar desde la terminal de Windows

Desde la carpeta que contiene `gradlew.bat`:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "com.example.sabacontinuidad.viewmodel.ReporteFormTest"
```

Después de ejecutar la tarea, abre el informe HTML:

```text
app/build/reports/tests/testDebugUnitTest/index.html
```

## 8. Comprobación manual del flujo completo

Las pruebas unitarias cubren las reglas del formulario. Para comprobar también la integración entre Android, Room y Supabase:

1. Inicia sesión con una cuenta de trabajador.
2. Selecciona un parking y un equipo activo de esa sede.
3. Escribe una descripción de nueve caracteres y comprueba la validación. Completa la descripción, revisa los datos y envía el reporte.
4. Anota el ID del ticket y búscalo en **Incidentes**.
5. Desde otra cuenta, selecciona el mismo parking y comprueba que el ticket figure en **Resumen**. Revisa que los incidentes personales de esa segunda cuenta correspondan a su propio usuario.
6. Con una cuenta supervisora, abre el detalle de esa sede y consulta **Indicadores**.

Para comprobar el flujo sin red, inicia sesión y carga primero la sede y el equipo. Desconecta el dispositivo, registra el reporte y comprueba que quede pendiente. Recupera la conexión, ejecuta la sincronización con la misma cuenta y verifica que el ticket enviado aparezca en el resumen compartido.
