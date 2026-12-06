# InduztekApp

Aplicación Android para registrar en terreno los protocolos de prueba y mantención de equipos eléctricos (transformadores, relés de protección, celdas, cables) de **Induztek Ingeniería SpA**. Permite dejar un registro estructurado de cada prueba en el momento en que se realiza y consultar el historial de cada equipo, incluso sin conexión.

Proyecto de la asignatura **DSY1105 – Desarrollo de Aplicaciones Móviles** (Duoc UC), Evaluación Final Transversal (EFT). Todos los datos son ficticios.

Backend (microservicios Spring Boot): [DemoInduztek-microservicio](https://github.com/Pedro420-z/DemoInduztek-microservicio)

## Funcionalidades

- Inicio de sesión contra `usuarios-service` (con modo sin conexión para el último usuario que ingresó en el teléfono).
- Cambio obligatorio de la contraseña temporal en el primer ingreso.
- El Jefe Técnico crea los usuarios (elige el rol; la contraseña temporal la genera el servidor y se envía por correo).
- Técnico e Ingeniero pueden crear clientes e instalaciones.
- El Jefe Técnico ve el perfil de cada trabajador (rol, RUT, correo, teléfono y estado) y puede activar o desactivar sus cuentas desde el menú **Trabajadores**.
- Cuatro perfiles: Técnico, Ingeniero, Jefe Técnico y Cliente.
- Alta de equipos con TAG, tipo, datos de placa y foto de la placa. La foto se sube a `equipos-service`: el archivo queda en una carpeta del servidor y la base de datos guarda solo su URL. Solo el Jefe Técnico puede editar un equipo; los equipos no se eliminan.
- Creación de protocolos y registro de mediciones por prueba (aislación, TTR, devanados, contactos, operación de relé), con resultado calculado al instante.
- Validación de instrumentos (se bloquean los de calibración vencida) y de rangos de medida.
- Cierre de visita con acta y datos de quien recibe.
- Revisión del protocolo: formalizar, observar o anular, con motivo obligatorio.
- Historial de protocolos por equipo. Protocolos, visitas y actas no se eliminan; solo se puede eliminar una prueba de un protocolo, tras tres advertencias.
- Sugerencia de temperatura y humedad ambiente desde una API externa de clima (Open-Meteo), que el técnico puede corregir antes de guardar.
- Trabajo sin conexión: lo que se registra sin red queda en una cola local y se sincroniza solo al volver la conexión. Al terminar, una notificación avisa cuántos cambios se enviaron y si alguno falló.
- Menú de usuario en todas las pantallas (ícono de persona, arriba a la derecha) con las acciones del rol y **Cerrar sesión**.
- Perfil Cliente: solo ve los equipos, visitas y actas de su propia empresa. Ve todos sus protocolos salvo borradores y anulados; los observados y los aún no formalizados aparecen como "Pendiente de formalización".

## Recursos del dispositivo

| Recurso | Para qué se usa | Permiso | Dónde está |
| --- | --- | --- | --- |
| **Cámara** | Fotografía de la placa del equipo al darlo de alta; se reduce y se sube al servidor | `CAMERA` (se pide al usar la cámara) | `util/FotosPlaca.kt`, `FileProvider` |
| **Estado de la red** | Aviso "Sin conexión" en todas las pantallas y envío automático de la cola cuando vuelve la señal | `ACCESS_NETWORK_STATE` (normal: Android lo concede al instalar) | `util/MonitorConexion.kt`, `ui/components/EstadoRed.kt` |
| **Notificaciones** | Avisar al técnico que los cambios hechos sin conexión llegaron al servidor (o cuáles fallaron), aunque no esté mirando la app | `POST_NOTIFICATIONS` (Android 13+, se pide al personal al iniciar sesión) | `util/Notificaciones.kt`, canal "Sincronización" |

Si el usuario rechaza el permiso de notificaciones, la app sigue funcionando y sincroniza igual; solo no muestra el aviso.

## Tecnologías

- Kotlin, Jetpack Compose y Material Design 3
- Arquitectura MVVM (`ViewModel`, `StateFlow`)
- Navigation Compose
- Los datos viven en los microservicios (MySQL). En el teléfono solo se guardan la sesión (`SharedPreferences`), una caché de consultas y la cola de operaciones pendientes (archivos JSON)
- Retrofit, OkHttp y Gson para consumir los microservicios propios y la API externa de clima (Open-Meteo)
- Pruebas: JUnit 4, MockK y kotlinx-coroutines-test; cobertura con JaCoCo

## Requisitos

- Android Studio actualizado (con soporte para `compileSdk`/`targetSdk` 37)
- JDK 11 o superior (el JDK integrado de Android Studio sirve)
- Dispositivo o emulador con Android 8.0 (API 26) o superior
- Conexión a internet la primera vez, para que Gradle descargue las dependencias
- Los microservicios corriendo en el PC (ver el repositorio del backend) y Laragon con MySQL encendido

## Cómo ejecutarla

1. Clonar el repositorio: `git clone https://github.com/eldeldeldede/InduztekApp.git`
2. Abrir la carpeta en Android Studio y esperar la sincronización de Gradle.
3. Encender MySQL en Laragon y levantar Eureka, los microservicios y el API Gateway (`iniciar-servicios.bat`, o los pasos del README del backend).
4. Elegir un emulador y presionar **Run**.

La app se conecta al PC desde el emulador por `10.0.2.2` (API Gateway en el puerto 8080, definido en `network/ApiConfig.kt`; el gateway reparte las llamadas a los microservicios). El proyecto usa `targetSdk = 36`: con Android 17 y `targetSdk` 37 el acceso a direcciones de red local requiere un permiso adicional.

Al primer arranque del backend se cargan datos de ejemplo (empresas, usuarios, instrumentos, equipos y actas).

## Endpoints utilizados

### API externa (Open-Meteo, sin clave)

Se consume con Retrofit (`network/ClimaApi.kt`) directamente por https, sin pasar por el gateway ni guardar datos en nuestra base. Se usa en la pantalla del protocolo, botón **Sugerir según el clima actual**.

| Método | URL | Uso |
| --- | --- | --- |
| GET | `https://api.open-meteo.com/v1/forecast?latitude=-33.45&longitude=-70.66&current=temperature_2m,relative_humidity_2m` | Temperatura y humedad actuales para precargar las condiciones ambientales |

### Microservicios propios (vía API Gateway `http://10.0.2.2:8080`)

| Servicio | Método y ruta |
| --- | --- |
| usuarios-service (8081) | `GET /api/roles`, `GET /api/usuarios`, `GET /api/usuarios/{id}`, `POST /api/usuarios`, `POST /api/usuarios/login`, `PUT /api/usuarios/{id}`, `PUT /api/usuarios/{id}/contrasena`, `PUT /api/usuarios/{id}/estado`, `POST /api/usuarios/recuperacion`, `POST /api/usuarios/recuperacion/confirmar` |
| equipos-service (8082) | `GET /api/regiones`, `GET /api/comunas`, `GET /api/tipos-equipo`, `GET/POST /api/equipos`, `GET/PUT /api/equipos/{id}`, `GET/POST /api/equipos/{id}/foto`, `GET/POST /api/instalaciones`, `GET/PUT /api/instalaciones/{id}` |
| protocolos-service (8083) | `GET /api/tipos-prueba`, `GET/POST /api/instrumentos`, `GET/PUT /api/instrumentos/{id}`, `GET/POST /api/instrumentos/{id}/calibraciones`, `GET/POST /api/protocolos`, `GET/PUT /api/protocolos/{id}`, `POST /api/protocolos/{id}/pruebas`, `DELETE /api/protocolos/{id}/pruebas/{pruebaId}`, `POST /api/protocolos/{id}/registrar`, `POST /api/protocolos/{id}/observar`, `POST /api/protocolos/{id}/formalizar`, `POST /api/protocolos/{id}/anular`, `GET/POST /api/visitas`, `GET /api/visitas/{id}`, `POST /api/visitas/{id}/cierre`, `POST /api/visitas/{id}/recepcion` |
| reportes-service (8084) | `GET /api/reportes/equipos`, `GET /api/reportes/equipos/{id}/historial`, `GET /api/reportes/actas`, `GET /api/reportes/protocolos-atrasados` |

La documentación interactiva (Swagger/OpenAPI) de cada servicio está en `http://localhost:<puerto>/swagger-ui.html`: cada endpoint tiene su descripción, el encabezado `X-Usuario-Id` cuando lo exige y los códigos de respuesta posibles. Entre ellos, los microservicios se comunican con OpenFeign a través de Eureka (ver el README del backend).

## Usuarios

Contraseña de todos: `Induztek2026` (temporal: la app pide cambiarla en el primer ingreso).

| Perfil | Correo |
| --- | --- |
| Jefe Técnico | jefe@induztek.cl |
| Ingeniero | camila.rojas@induztek.ejemplo |
| Técnico | diego.soto@induztek.ejemplo |
| Cliente | mfuentes@envpacifico.ejemplo |
| Cliente | tleiva@losaromos.ejemplo |

Los demás usuarios los crea el Jefe desde el menú (**Crear usuario**). La contraseña temporal llega al correo del nuevo usuario por Gmail (ver el README del backend).

## Firma de la aplicación (APK y .jks)

La versión release se firma con el almacén de claves propio del proyecto:

| Archivo | Ubicación | Contenido |
| --- | --- | --- |
| Almacén de claves | `keystore/induztek.jks` | Clave `induztek` (PKCS12) con el certificado del equipo |
| Datos del almacén | `keystore.properties` (raíz) | Ruta del `.jks`, alias y contraseñas que lee Gradle |
| Configuración | `app/build.gradle.kts` → `signingConfigs { create("release") }` | Lee `keystore.properties` y se asigna al `buildType` release |
| APK firmado | `app/release/app-release.apk` | Versión 1.1 (`versionCode` 2) |

Para generar el APK firmado:

1. En Android Studio, **Build → Generate Signed App Bundle or APK… → APK**, elegir `keystore/induztek.jks` con el alias `induztek` y la variante **release**. También se puede ejecutar `gradlew assembleRelease`, que toma la firma desde `build.gradle.kts`.
2. El APK queda en `app/release/` (asistente) o en `app/build/outputs/apk/release/` (Gradle).
3. Instalarlo en el emulador o en un celular para comprobar que abre y se conecta a los microservicios.

Para revisar la firma: `apksigner verify --print-certs app-release.apk` muestra el certificado *CN=Gonzalo Bahamondes, O=Duoc UC*.

> El `.jks` y sus contraseñas están en el repositorio porque la evaluación lo exige. En un proyecto real nunca se publican: se guardan fuera del repositorio o en un gestor de secretos.

![APK firmado y .jks](docs/captura-apk-jks.png)

## Estructura

```
app/src/main/java/cl/induztek/app/
├── data/          Sesión y seguridad
├── local/         Cola de operaciones pendientes y almacenamiento sin conexión
├── network/       Retrofit: cliente, direcciones, DTOs y resultados de red
├── repository/    Acceso a los microservicios, caché y sincronización
├── model/         Entidades y estados de pantalla
├── validacion/    Reglas de negocio y validaciones en Kotlin puro
├── viewmodel/     ViewModels de cada pantalla
├── navigation/    Rutas y grafo de navegación
├── ui/            Pantallas, componentes reutilizables y tema
└── util/          Utilidades (fotos de placa, conexión, notificaciones)
```

## Pruebas

205 pruebas unitarias (JUnit 4) en `app/src/test`, en dos grupos:

- **ViewModels** (`viewmodel/`): con **MockK** se reemplazan los repositorios por objetos falsos (`mockkObject(Repositorios)`, `coEvery { … } returns …`), se ejecuta la acción del ViewModel y se verifica el estado de la pantalla (`assertEquals`) y las llamadas al servidor (`coVerify`). Las corrutinas se ejecutan con `UnconfinedTestDispatcher` (kotlinx-coroutines-test). Cubren login (incluido el modo sin conexión), cambio y recuperación de clave, usuarios, clientes, instalaciones, equipos, visitas, protocolos, mediciones y cierre de visita.
- **Validaciones y reglas de negocio** (`validacion/`, `local/`): RUT, formularios, criterios de resultado de cada prueba eléctrica, conversión de unidades, estados del protocolo y cola sin conexión. Son Kotlin puro, sin mocks.

**Cobertura** (JaCoCo, tarea `coberturaLogica`): **98,9 % de líneas** y **96,0 % de instrucciones** de la lógica de la app, es decir, los paquetes `viewmodel` y `validacion`. Las pantallas (`ui`), la navegación y los repositorios quedan fuera de la medición: las pantallas se prueban usando la app y los repositorios hablan con la red, por lo que en las pruebas se reemplazan con MockK.

Cómo ejecutarlas:

- Todas: clic derecho en `app/src/test` → *Run Tests*, o `gradlew testDebugUnitTest`.
- Con informe de cobertura: `gradlew coberturaLogica` y abrir `app/build/reports/jacoco/coberturaLogica/html/index.html`.

Las pruebas eléctricas se modelan con una jerarquía sellada (`PruebaElectrica`) cuyas subclases implementan cada una su propia evaluación y validación de parámetros (herencia y polimorfismo). Las reglas de validación de formularios están centralizadas en `ValidacionesFormulario`.

## Cambios para la Evaluación Final

Correcciones pedidas en la defensa de la Evaluación Sumativa 3 y mejoras:

- Menú de usuario disponible en todas las pantallas.
- Mostrar/ocultar contraseña independiente en cada campo (cambio y recuperación de clave).
- Pruebas unitarias de ViewModels con MockK y medición de cobertura con JaCoCo (98,9 %).
- Notificación al terminar la sincronización, con permiso en tiempo de ejecución (recurso nativo).
- Foto de placa guardada en el servidor (`equipos-service`) y en la base de datos solo su URL; el historial del equipo la descarga desde ahí.
- Firma del APK configurada en `build.gradle.kts`, con el `.jks` en el repositorio.
- Backend: documentación Swagger de todos los endpoints y comunicación entre microservicios con OpenFeign y Eureka, en lugar de URL fijas.

## Integrantes

- Gonzalo Bahamondes ([@eldeldeldede](https://github.com/eldeldeldede))
- Pedro Cid ([@Pedro420-z](https://github.com/Pedro420-z))

Tablero de trabajo: [Trello](https://trello.com/b/SjTLmmp4/proyecto-aplicaciones-moviles)

### Evidencia de trabajo colaborativo

Los commits de cada integrante se ven en la pestaña *Insights → Contributors* de cada repositorio:

- [InduztekApp – Contributors](https://github.com/eldeldeldede/InduztekApp/graphs/contributors)
- [DemoInduztek-microservicio – Contributors](https://github.com/Pedro420-z/DemoInduztek-microservicio/graphs/contributors)

También se pueden contar desde la consola de cada repositorio con `git shortlog -sn`.
