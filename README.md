# GesturePlayer · NUI Music Player

> Reproductor de música controlado por gestos — Java HttpServer + TensorFlow.js (Teachable Machine)

---

## Estructura del proyecto

```
GesturePlayer/
├── run.bat                          ← Compilar + arrancar (Windows)
├── run.sh                           ← Compilar + arrancar (Linux/macOS)
├── README.md
└── src/
    └── main/
        ├── java/com/gestureplayer/
        │   └── Main.java            ← Servidor Java (HttpServer nativo JDK)
        └── resources/static/
            ├── index.html           ← Frontend NUI
            └── styles.css           ← Estilos modo oscuro
```

---

## Requisitos

| Herramienta | Versión mínima |
|---|---|
| Java JDK | 17 o superior |
| Navegador | Chrome / Edge (acceso a webcam) |
| Red | Acceso a CDN de TensorFlow.js |

---

## Arranque rápido (Windows)

```bat
cd GesturePlayer
run.bat
```

Luego abre **http://localhost:8080** en Chrome/Edge.

---

## Endpoints REST del servidor Java

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/` o `/index.html` | Sirve el frontend |
| `GET` | `/styles.css` | Sirve la hoja de estilos |
| `POST` | `/api/evento` | Registra un evento de gesto |
| `GET` | `/api/historial` | Devuelve todos los eventos en JSON |

### Ejemplo: POST /api/evento

**Body JSON:**
```json
{ "gesto": "play", "confianza": "0.9321" }
```

**Respuesta:**
```json
{
  "status": "ok",
  "entrada": "2026-11-27 16:30:00 | Gesto: play | Confianza: 0.9321"
}
```

---

## Modelo de Teachable Machine

- **URL:** `https://teachablemachine.withgoogle.com/models/7bs3S1jWG/`
- **Clases esperadas:** `play` (palma abierta), `pausa` (puño cerrado), `neutro` (fondo/sin mano)
- **Umbral de confianza:** 85 %
- **Latencia mínima:** 500 ms (el gesto debe mantenerse estable)

---

## Cómo usar

1. Ejecuta `run.bat` → el servidor Java arranca en el puerto 8080.
2. Abre `http://localhost:8080` en Chrome.
3. Pulsa **"Iniciar Cámara y Modelo"** — se cargará el modelo desde Teachable Machine.
4. Muestra tu mano a la cámara:
   - **✋ Palma abierta** → Play (si la confianza ≥ 85 % durante 500 ms)
   - **✊ Puño cerrado** → Pausa
   - **Sin mano** → Neutro (sin acción)
5. El panel lateral muestra el historial de eventos confirmados por el servidor Java.
6. Opcionalmente sube un `.mp3` local con el botón "📂 Subir MP3 local".
