# Aprendo IA Jugando en Santiago

Aplicación Android en Kotlin y Jetpack Compose para recorrer puntos de Santiago, escanear códigos QR y aprender Inteligencia Artificial mediante cápsulas breves.

## Requisitos de desarrollo

- Android Studio y JDK 21.
- Android SDK 36.
- Dispositivo o emulador Android 8.0 (API 26) o posterior.
- Cámara para probar lectura automática de QR y selfies.

Abre esta carpeta en Android Studio y ejecuta **Run**. Gradle usa el wrapper del proyecto. La primera sincronización descarga las bibliotecas de Android, Compose, Room, CameraX y ML Kit.

## Acceso de demostración

- Administrador: alias `Admin`, contraseña `123`.
- Generador de Contenido: alias `GenCont`, contraseña `123`.
- Cliente: crea uno o varios perfiles con el formulario de registro; cada perfil usa su propia contraseña.

Los dos accesos de staff son cuentas fijas del caso de estudio. Los jugadores, sus asignaciones de temas y el historial se guardan en SQLite en el teléfono.

## Funciones incluidas

- 15 pantallas del caso con una función `@Preview` de Android Studio para cada diseño.
- Registro de varios jugadores locales, selección de perfil, autenticación por contraseña y edición de datos.
- Asignación de dos temas diferentes por perfil y gestión de cápsulas asociadas a puntos.
- Panel de administración para crear puntos y códigos QR. El código QR se genera en el dispositivo y se puede imprimir desde la pantalla.
- Mapa esquemático offline del centro de Santiago, filtros por estado, buscador y detalle cultural de cada lugar.
- Lectura de códigos con CameraX y ML Kit; también hay entrada manual para probar los recorridos sin cámara.
- 10 puntos por el primer QR de cada punto y 100 puntos por la primera selfie en un lugar turístico.
- Registro de videos vistos, selfies, puntaje, colección, progreso, notificaciones e historial separado por jugador.
- Selfies guardadas en la galería en Android 10 o posterior; en versiones anteriores se guardan en el espacio privado de la app.
- Aviso local del dispositivo al descubrir un QR si el jugador habilitó notificaciones.

## Estructura

```text
app/src/main/java/com/ejemplos/bars/
├── MainActivity.kt                 # Inicio de la app, permisos y navegación
├── database/
│   ├── Models.kt                   # Perfiles, puntos, cápsulas y actividades
│   ├── AppDaos.kt                  # Consultas SQLite observables
│   └── AppDatabase.kt              # Base Room y migración desde la versión inicial
└── ui/
    ├── components/                 # ViewModel, componentes comunes y QR
    ├── screens/                    # Una función Compose por pantalla/flujo
    └── theme/                      # Paleta y tema Material 3
```

Los colores de marca se cambian en `ui/theme/Color.kt`. Las pantallas son composables separados para que se puedan editar o previsualizar sin cambiar la navegación.

## Datos y servicios

La aplicación queda operativa sin una cuenta de nube: precarga puntos y cápsulas de muestra y guarda el avance en SQLite. Las coordenadas son aproximadas y el mapa se dibuja de forma local; el PDF no incluye endpoint ni clave de mapas. Los enlaces de video se abren dentro de la pantalla cuando el proveedor lo permite y también se ofrece abrirlos en el navegador.

La bandeja e historial de notificaciones funcionan localmente. Las notificaciones push remotas para nuevos videos o puntos cercanos requieren un proyecto de mensajería/backend que no venía con el caso. Las cuentas fijas y contraseñas son exclusivamente para demostración; un despliegue real debe usar autenticación y administración seguras en servidor.

## Firma de APK

‎El archivo.jks está en la carpeta "almacen de claves", llamado "almacen"; la key tiene el alias "jugando" y contraseña "duoc1234", nombre y apellido "Autumn Arcos", unidad organizacional "Informática y Telecomunicaciones", organización "Duoc UC", ciudad "Santiago", estado o provincia "Región Metropolitana", y código de país "CL"; el APK quedó en la carpeta "app\release", llamado "app-release.apk"
