# Shenlong Movil Launcher (v1.2.0)

Launcher moderno con estilo neón para celulares y tablets (Android 8.0+).
Kotlin + Jetpack Compose. Package: `com.shenlong.movil.launcher`

## Subirlo a GitHub y compilar el APK firmado

### 1. Crea tu keystore (una sola vez, en tu PC o en Termux)
```
keytool -genkeypair -v -keystore shenlong.keystore -alias shenlong -keyalg RSA -keysize 2048 -validity 10000
```
Guarda el archivo `shenlong.keystore` y las contraseñas en un lugar seguro. **No lo subas al repositorio** (el `.gitignore` ya lo bloquea).
Si lo pierdes no podrás publicar actualizaciones con la misma firma.

### 2. Convierte el keystore a Base64
- Linux / Mac / Termux: `base64 -w 0 shenlong.keystore > keystore.b64.txt`
- Windows (PowerShell): `[Convert]::ToBase64String([IO.File]::ReadAllBytes("shenlong.keystore")) | Set-Content keystore.b64.txt`

### 3. Crea los Secrets en GitHub
Repositorio > **Settings > Secrets and variables > Actions > New repository secret**

| Nombre | Valor |
|---|---|
| `KEYSTORE_BASE64` | Todo el contenido de `keystore.b64.txt` |
| `KEYSTORE_PASSWORD` | Contraseña del keystore |
| `KEY_ALIAS` | `shenlong` (o el alias que usaste) |
| `KEY_PASSWORD` | Contraseña de la llave (si es la misma, repítela) |

### 4. Sube el proyecto con GitHub Desktop
Crea el repositorio nuevo, agrega esta carpeta, haz *Commit* y *Push* a `main`.
Entra a la pestaña **Actions**: el flujo "Compilar APK" corre solo. Al terminar, descarga el APK en **Artifacts > Shenlong-Movil-Launcher-APK**.

Para publicar en *Releases*, crea una etiqueta: `v1.1.0`.

> Si todavía no pones los Secrets, el APK se compila igual pero firmado con la llave de depuración.

## Cambiar el package name
Edita `namespace` y `applicationId` en `app/build.gradle.kts` y renombra la carpeta `app/src/main/java/com/shenlong/movil/launcher`
(y la línea `package` de cada archivo `.kt`, además de la clase `LockAdminReceiver` en `proguard-rules.pro`).

## Qué incluye
- Inicio con reloj, buscador, dock, apps y carpetas. Desliza arriba: cajón de apps. Mantén presionado un espacio vacío: Ajustes.
- Cajón: cuadrícula o lista, A-Z / Z-A, letras laterales, búsqueda.
- Se adapta solo a celular, tablet, vertical y horizontal (columnas e íconos según el ancho, respeta muescas y teclado).
- Ajustes > Pantalla principal > **Permitir la rotación de la pantalla principal**.
- 9 colores neón fijos y **Multicolor** animado con velocidad e intensidad de brillo.
- 10 imágenes + 10 videos neón incluidos, e imagen/video propios desde la galería.
- Mostrar/ocultar apps una por una, todas a la vez, o con mantener presionado. Protección con PIN o huella.
- Donación con tu imagen y botones para copiar cuenta y CLABE SPEI.
- Gestos: doble toque = bloquear (con **administrador de dispositivo**, sin accesibilidad), deslizar abajo en el inicio = notificaciones, deslizar abajo en el cajón = cerrarlo.
- Dock en modo **Fijo** (hasta N apps y el logo al centro) o **Deslizable**. Carpetas en el inicio o en el dock.
- En el inicio: mantén presionada una app y arrástrala. A otra celda = moverla; sobre otra app = crear carpeta (o sobre una carpeta = agregarla); sobre el dock = fijarla ahí. El menú también tiene "Quitar del inicio".
- 32 temas (incluye festivos: Navidad, Reyes Magos, 14 de febrero, Día de las Madres, Día del Padre, Independencia, Día de Muertos, Halloween, Año Nuevo, Primavera, Día del Niño, Revolución), 10 estilos de panel/borde y 6 formas de ícono.
- Packs de iconos, respaldo/restauración, ahorro de batería con video.

## Fondos
Están en `app/src/main/assets/` (`backgrounds/`, `videos/`, `thumbs/`). Para cambiar un video, reemplaza el `.mp4` conservando el nombre (`v01.mp4` ... `v10.mp4`).
