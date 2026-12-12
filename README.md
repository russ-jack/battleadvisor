---
permalink: jakyri/battleadvisor/readme
title: README
type: note
---

# Battle Advisor

HUD táctico **100% client-side** para los combates de [Cobblemon](https://cobblemon.com/) en Minecraft 1.21.1. Calcula daño, velocidad y riesgo de OHKO, recuerda los movimientos revelados del rival y recomienda atacar o cambiar.

**Optimizado para DiosesMon**: level caps de gimnasios, Torre Batalla, Cobblemon 1.7.3 y Mega Showdown. Incluye sets de formas base y megas sin que una forma sobrescriba la otra.

![Vista previa del HUD](preview/hud-preview.png)

> La imagen es el mock de `preview/` renderizado con Motion + Playwright usando el mismo contrato visual que el HUD de Java.

## Compatibilidad verificada

| Componente | Versión |
| --- | --- |
| Minecraft | 1.21.1 |
| Fabric Loader | 0.16.10 o superior |
| Fabric API | 0.116.13+1.21.1 en DiosesMon Lite |
| Cobblemon | **1.7.3+1.21.1** en DiosesMon Lite |
| Mega Showdown | 1.8.4+1.7.3+1.21.1 |
| Java | 21 |

El código también **compila contra Cobblemon 1.6.1 y 1.8.4**; la compatibilidad declarada es `>=1.6.0 <1.9.0`. La referencia de desarrollo y tests es la versión exacta de DiosesMon Lite: Cobblemon 1.7.3.

Es un mod de cliente: no hace falta instalarlo en el servidor, no añade paquetes de red y no modifica los combates. Úsalo únicamente si las reglas del servidor permiten este tipo de ayuda visual.

## Instalación en DiosesMon

1. Descarga o compila `battleadvisor-1.6.0.jar`.
2. Cópialo en la carpeta `mods/` de tu instancia. En la instalación usada como referencia:
   ```text
   C:\Users\User\curseforge\minecraft\Instances\Diosesmon Oficial - Lite\mods
   ```
3. Mantén Cobblemon, Fabric API y Mega Showdown del pack; Battle Advisor no los sustituye.
4. Inicia Minecraft y entra en un combate.

## Uso

- Pulsa **H** para mostrar u ocultar el HUD en tiempo real, **incluso dentro de las pantallas de combate de Cobblemon**. La tecla se puede reasignar en *Controles → Battle Advisor*.
- **Arrastra el HUD con el ratón** y déjalo en cualquier posición, incluso pegado o parcialmente fuera de un borde. No vuelve automáticamente a los límites de la pantalla.
- **Arrastra cualquiera de las cuatro esquinas** para agrandar o achicar los paneles entre **40 % y 300 %**, conservando su centro. Los tiradores se muestran en las esquinas y el porcentaje aparece en la cabecera. La rueda y las teclas **+ / −** siguen disponibles como alternativa de accesibilidad.
- Pulsa **F8** para recuperar todos los paneles centrados al 100 % si los dejas fuera de la pantalla. Posición y escala se guardan; estas acciones se pueden reasignar en *Controles → Battle Advisor*.
- El HUD principal, el panel de cambios, Raid Advisor, Team Lab y Team Builder usan el mismo redimensionado por esquinas. En Team Lab, arrastra desde la cabecera para moverlo; la rueda sobre la lista desplaza Pokémon y sobre la cabecera/detalles cambia el zoom.
- Pulsa **B** para alternar entre **modo principiante** y **modo detallado**. El modo principiante explica efectividades y ubicaciones como `Equipo 2` o `Caja 5 · Hueco 28`.
- Pulsa **G** en dobles/multi para cambiar el objetivo rival analizado. También puedes hacer **clic derecho sobre la línea del rival**.
- Pulsa **P** para abrir el **Team Lab**, incluso desde el lobby de una raid.
- Pulsa **V** para mostrar u ocultar el **panel de cambios sugeridos**. Usa únicamente Pokémon vivos del equipo admitido en el combate, nunca la PC: muestra 2 opciones en singles y 4 en dobles/multi, según el número de rivales activos. El panel tiene posición y escala independientes del Raid Advisor.
- Pulsa **N** para abrir el **Battle Team Builder** antes de un combate. Propone equipos de 3 para singles o 4 para dobles usando equipo + PC; **Anterior/Siguiente** recorre alternativas y un clic en una carta muestra u oculta sus detalles.
- El estado de activado/desactivado del HUD principal y del panel de cambios se guarda entre sesiones.
- El HUD aparece centrado arriba, sin tapar los retratos del equipo ni el marcador. No se dibuja nada fuera de combate.

## Raid Advisor automático

Al abrir una raid de DiosesMon, el mod lee `RaidsClientState` por reflexión (especie, aspectos y estrellas) y muestra junto al lobby un panel con:

- Jefe y tipos detectados, sin seleccionarlos manualmente.
- Tarjeta junto a la silueta con **retrato del jefe, nombre y tipos** para que no tengas que reconocerla solo por su forma.
- Tipos de ataque eficaces, resistencias e inmunidades del jefe.
- Tus **3 mejores Pokémon de equipo/PC**, su retrato, mejor movimiento, efectividad y daño.
- Ubicación exacta para elegirlos rápido: `C3-H12` significa **Caja 3, hueco 12**; `E2` significa **segundo Pokémon del equipo**.
- Cuál elegir con **“Entra con el #1 · sin cambios”**.

El cálculo se hace en segundo plano. Los retratos se descargan una sola vez desde PokeAPI y se guardan en `config/battleadvisor/sprites/`; si no hay internet o el retrato aún no está listo, aparece la inicial del Pokémon sin bloquear el juego.

## Team Lab (equipo y PC)

La pantalla **P** recomienda Pokémon de tu equipo y de todas las cajas de la PC que Cobblemon haya sincronizado. Si la abres desde el lobby, los tipos del jefe ya vienen seleccionados:

1. Selecciona uno o dos tipos del jefe/rival y revisa **Ataca con**, resistencias e inmunidades.
2. Filtra por **Todo / Equipo / PC**.
3. Revisa el ranking por daño ofensivo, defensa ante los STAB del jefe, PS y PP disponible.
4. Pulsa la franja **Mejor PC** para ver directamente esa opción con su `Caja-Hueco`, o elige cualquier tarjeta.
5. Revisa sus cuatro movimientos con las etiquetas `MEJOR`, `OPCIÓN`, `EVITA`, `NO USAR` y `APOYO`.

Para leer la PC es necesario **abrirla una vez en el juego**: Cobblemon solo envía su contenido al cliente después de sincronizarla. El análisis es client-side y no mueve ni modifica Pokémon.

### Qué muestra

- **Rival**: nombre, nivel real, tipos y `SET ?` cuando no existe un set curado.
- **Velocidad**: stat efectiva, riesgo de Pañuelo Elegido y efectos de Tailwind/Trick Room.
- **Habilidad, objeto y movimientos revelados**, guardados por especie. El registro completo de Cobblemon cubre también habilidades de addons.
- **PP**: valores exactos `actual/máximo` en tus movimientos y estimación `~PP` del rival por usos; último movimiento, repeticiones y bloqueo Choice.
- **Cuatro movimientos**: efectividad, rango de daño, `OHKO`, `OHKO?`, `2HKO`, estados y bloqueo por objeto Elección. Un movimiento con PP 0 no se recomienda.
- **Rival probable**: ataque más peligroso según daño, precisión, prioridad, PP, historial y Choice. Es una estimación, no una lectura de la IA del servidor.
- **Campo**: clima, terreno, Trick Room, Tailwind, pantallas, Trampa Rocas, Púas y Red Viscosa.
- **Acción sugerida**: compara daño, riesgo de entrada y turnos estimados para el KO antes de atacar o cambiar; un ataque `0x` nunca se elige como mejor ataque. En raids, 1v1 o estados de atrapado no sugiere cambios imposibles.
- **Tres opciones explicadas**: ataque, cambio y apoyo/alternativa con una puntuación táctica 0–100. La cifra compara opciones, **no es una probabilidad de victoria**. El modo principiante explica el motivo con lenguaje sencillo.
- **Cambio rival posible**: si el equipo rival sincronizado tiene un relevo que resiste una amenaza importante, muestra la hipótesis. Es una estimación táctica, nunca una lectura de la decisión del servidor.

## Motor táctico

- Tabla de tipos completa Gen 1–9, inmunidades y multiplicadores dobles.
- Fórmula de daño al **nivel real del combate**, no solo Nv100. Esto es importante para los level caps por medalla y los pisos de la Torre Batalla de DiosesMon.
- STAB, efectividad, clima, pantallas, terreno, objetos Choice/Life Orb/Expert Belt, boosts, quemadura y habilidades comunes. Levitate y otras inmunidades se infieren de la especie/forma o se confirman por log; Mold Breaker/Turboblaze/Teravolt las ignoran.
- PS rival estimado por especie, nivel y spread cuando Cobblemon solo expone un porcentaje, evitando porcentajes absurdos por el valor provisional `maxHp=1`.
- Velocidad con boosts, parálisis, Choice Scarf, Tailwind y Trick Room; los movimientos de prioridad se explican en la recomendación.
- Cambios puntuados por resistencias, inmunidades, daño ofensivo, PS, velocidad y daño de entrada por hazards.
- Clima y pantallas expiran tras 5 turnos; Tailwind tras 4; Trick Room y terreno tras 5. Los mensajes de finalización también limpian el efecto.
- Los movimientos de estado revelados **no** se cuentan como amenazas ofensivas de su tipo.

### Sets incluidos

`competitive_sets.json` contiene **1.378 sets**: meta competitivo, legendarios, paradoja y formas de Mega Showdown. Hay alternativas por especie, formato y rol, no un único set presentado como correcto. Cada entrada importada conserva `source`, `format` y `setName`.

Las fuentes son **Smogon dex** y **Showdown stats**, con atribución incluida en `NOTICE.md`. `tools/import_competitive_sets.py` vuelve a generar la biblioteca y `move_data.json` usando datos públicos de `play.pokemonshowdown.com/data`; solo hace falta internet al actualizar los recursos, no durante los combates.

Si el rival es una fusión, un Pokémon custom o no tiene set, el motor genera un spread competitivo y asume STAB marcado como estimación. Nunca presenta esos datos como exactos.

### Base experta y aprendizaje local

- Raids y Team Lab pueden mostrar rol, estrategia, fuente y número de sets alternativos del Pokémon seleccionado.
- Pulsa **L** para activar/desactivar el aprendizaje local. Está **desactivado por defecto** y solo cuenta movimientos y cambios realmente observados.
- Los datos se guardan en `config/battleadvisor/learning.json`; no incluyen chat ni identificadores personales y no se suben a ningún servicio.
- La predicción combina daño, estado, historial del combate y recuentos locales, marcando `local` cuando usa esa experiencia.

## Configuración

Se genera `config/battleadvisor.json` al iniciar el cliente. Edítalo con Minecraft cerrado o reinicia después de cambiarlo.

```json
{
  "hudEnabled": true,
  "anchor": "TOP_CENTER",
  "offsetX": 0,
  "offsetY": 8,
  "scale": 1.0,
  "opacity": 1.0,
  "compact": false,
  "beginnerMode": true,
  "learningEnabled": false,
  "raidCustomPosition": false,
  "raidScale": 1.0,
  "switchAdvisorEnabled": true,
  "switchCustomPosition": false,
  "switchScale": 1.0,
  "teamCustomPosition": false,
  "teamScale": 1.0
}
```

| Opción | Valores |
| --- | --- |
| `anchor` | `TOP_CENTER`, `TOP_LEFT`, `TOP_RIGHT`, `BOTTOM_CENTER` |
| `offsetX` | Posición horizontal libre en píxeles GUI; solo se limita contra overflow numérico |
| `offsetY` | Posición vertical libre en píxeles GUI; en `BOTTOM_CENTER` es el margen inferior |
| `scale` | 0.40 a 3.00 |
| `opacity` | 0.35 a 1.0; afecta al fondo y borde, no a la legibilidad del texto |
| `compact` | `true` oculta movimientos vistos/campo y reduce el panel a 300×128 |
| `beginnerMode` | `true` muestra explicaciones simples; se cambia con B |
| `learningEnabled` | `false` por defecto; L activa/desactiva el aprendizaje agregado local |
| `raidScale`, `switchScale`, `teamScale` | 0.40 a 3.00; posiciones independientes mediante `raidX/Y`, `switchX/Y` y `teamX/Y` |
| `switchAdvisorEnabled` | `true` muestra el panel de cambios cuando hay recomendaciones válidas; se cambia con V |

## Lectura del log de combate

El mod escucha `ClientBattle.getMessages()` y el chat, y acepta formatos en inglés y español, con o sin prefijo de actor:

```text
[Crobat] ¡Crobat ha usado Tajo Aéreo en Tyranitar de Enoch!
[Barco... de Jack_kai ha usado [Roca Afilada] en Crobat!
The opposing Toxapex used Scald on Garchomp!
Toxapex restored a little HP using its Black Sludge!
```

La resolución de movimientos ocurre en tres pasos:

1. Registro de Cobblemon (`Moves.INSTANCE`), incluidos movimientos de addons/datapacks. Tiene prioridad para respetar los datos reales del juego.
2. Diccionario local (`MoveDatabase`) como respaldo, con alias en inglés y español.
3. Estimación neutral marcada (`TIPO ?`, potencia 80 y `~`) si nadie lo reconoce. El movimiento **no se descarta**.

Las líneas del jugador/aliados no contaminan la memoria del rival, los duplicados chat/log se ignoran y los turnos se leen de `Turno N` / `Turn N`.

## Compilar y probar

Requiere JDK 21 y Gradle 8.12.1.

```powershell
$env:JAVA_HOME = "C:\ruta\al\jdk-21"
gradle --no-daemon clean build
```

El artefacto queda en `build/libs/battleadvisor-1.6.0.jar`.

```powershell
gradle --no-daemon test
```

La suite de tests cubre los 1.378 sets y 368 movimientos importados, fuentes y alternativas, aprendizaje persistente local, Golpe Sísmico, Psicocarga, tabla de tipos, guías para principiantes, tres acciones puntuadas y apoyo según la situación, posiciones fuera de pantalla, retrato/nombre del jefe en raids, escala 40–300 % con centro preservado, daño, OHKO/2HKO, Choice incluso con inmunidad, velocidad, prioridad, cambios por ritmo de KO, entradas letales por ataques/hazards, Parental Bond, PP rival, cambios rivales estimados, Tailwind, Trick Room, terrenos, expiración independiente de pantallas, level caps, logs EN/ES y memoria del rival. El panel de cambios también tiene regresiones para formato por rivales activos, especies duplicadas, debilitados, clima real, entradas letales e invalidación de caché; el layout verifica las cuatro esquinas y el redimensionado en ambas direcciones conservando el centro.

Para comprobar otra versión de Cobblemon:

```powershell
gradle --no-daemon '-Pcobblemon_version=1.8.4+1.21.1' compileJava
```

La integración continua está en `.github/workflows/battleadvisor.yml`: compila, ejecuta tests y publica el `.jar` como artifact.

## Vista previa del HUD

```powershell
cd preview
npm install
node capture.mjs
```

Genera `hud-preview.png`, `hud-preview-1920x1080.png`, `hud-preview-hidden.png` y `report.json` con aserciones de tamaño, colores, cuatro filas, recomendación, solapamientos y toggle con H.

## Limitaciones conocidas

- El cálculo es una **estimación táctica**, no una simulación completa de Pokémon Showdown.
- Tera, Dynamax/Gigantamax, Z-Moves, críticos y efectos secundarios no se modelan todavía. Mega Showdown sí tiene sets de varias megas.
- Fusiones y especies custom usan el fallback marcado `SET ?`; para recomendaciones exactas hacen falta sus stats y sets del servidor.
- Clima con rocas de duración, pantallas con Arcilla Luz y habilidades que alteran duración todavía usan la duración base.
- En dobles/multi la atribución de actores es conservadora y puede no distinguir a todos los aliados.
- Los sets rivales son suposiciones competitivas; un spread distinto puede cambiar el resultado.

## Licencia y marca

Código bajo [MIT](LICENSE). Proyecto no oficial: no está afiliado a DiosesMon, Cobblemon, Mojang, Nintendo, Game Freak ni The Pokémon Company.