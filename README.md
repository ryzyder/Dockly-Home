# Dockly Home

Launcher ligero para Android TV / Google TV con diseño de **cristal** (estilo Liquid Glass): fichas 16:9, orden por uso, fondos que cambian según la app enfocada, modo kiosco y app de inicio con vigilante. Solo launcher: sin juegos, video, TV ni biblioteca. La pantalla principal usa vistas nativas de Android.

Es la versión «solo launcher» de [Dockly Launcher](https://github.com/ryzyder/Dockly-Launcher).

## Interfaz
- Pulsa arriba desde la primera fila y OK para abrir el centro de control. Elige entre Lago, Bruma y Mosaico y configura cinco, seis o siete apps por fila.
- Mantén OK sobre una app para ver sus acciones.
- En Apariencia puedes elegir un fondo, activar la textura y ajustar la intensidad. Los reflejos de las escenas animadas se detienen tras 25 segundos sin interacción y al pausar el inicio.

## Funciones
- **Inicio:** apps instaladas ordenadas por uso; fijar, mover, ocultar, carátula propia y eliminar o borrar datos (pulsación larga sobre una ficha).
- **Inicio automático y kiosco:** app por defecto al arrancar con vigilante; modo kiosco (desbloqueo: Atrás ×10).
- **Estilo de cristal ajustable** (simple / normal / intenso) y temas.
- **Fondo por app:** color del icono, hasta 5 fondos propios por app (con selector de imágenes propio si el equipo no tiene el del sistema) y, opcionalmente, fondos de películas de las plataformas conocidas desde TMDB **con tu propia clave gratuita** (no incluida).
- **Actualizaciones** (variante `directa`): *Opciones → Actualizaciones → Buscar actualización* instala la última versión de este repositorio.

## Variantes
| | `directa` (GitHub) | `play` (Google Play) |
|---|---|---|
| Actualización desde GitHub | sí | no |
| Permiso de instalar paquetes | sí | no |

## Descargar
En [Releases](../../releases) está `Dockly-Home-vX.Y.Z.apk`, con el SHA-256 de la firma y del APK en las notas. Instálalo encima de la versión anterior: misma firma, se conservan los datos.

## Compilar
JDK 17 y Android SDK; copia `local.properties.example` a `local.properties` y `keystore.properties.example` a `keystore.properties`.

```
gradle assembleDirectaRelease    # GitHub (autoactualización)
gradle assemblePlayRelease       # Google Play
```

## Fondos de películas (TMDB)
Opcional y desactivado por defecto. Cada usuario crea su clave gratuita en themoviedb.org (uso personal) y la pone en *Opciones → Fondo por app*.
*This product uses the TMDB API but is not endorsed or certified by TMDB. Watch provider data: JustWatch.*

## Licencia
Ver el archivo `LICENSE` si existe; si no, todos los derechos reservados por el autor.
