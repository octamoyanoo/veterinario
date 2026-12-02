# SIRA — Sistema de Gestión Veterinaria (Pacientes y Turnos)

Aplicación cliente/servidor dividida en:
- **Frontend (`proyecto/`)**: JavaFX 21 con FXML (Scene Builder), Maven y cliente HTTP REST (`java.net.http.HttpClient`) con autenticación JWT. **No almacena datos localmente (salvo el token JWT)**.
- **Backend (`../backend/`)**: API REST con Node.js, Express, MySQL, `bcryptjs` para hash de contraseñas y `jsonwebtoken` (JWT) para autenticación y control de perfiles (`admin` y `user`).

---

## 🔐 Perfiles y Credenciales Iniciales

Al inicializar la base de datos con `npm run init-db`, se crean dos usuarios con contraseñas encriptadas (`bcrypt`):

| Rol | Email | Clave | Permisos |
| :--- | :--- | :--- | :--- |
| `admin` | `admin@sira.com` | `admin123` | Alta, consulta, modificación y borrado de pacientes y turnos |
| `user` | `user@sira.com` | `user123` | Consulta de pacientes y solicitud de turnos (`POST /api/turnos`) |

---

## 🗄️ 1. Configurar MySQL y Backend

1. Entrar a `backend/`:
   ```bash
   cd ../backend
   ```
2. Configurar `.env` con las credenciales de tu servidor MySQL (revisar `DB_USER` y `DB_PASSWORD`).
3. Instalar dependencias (si aún no se hizo) e inicializar base de datos y datos semilla:
   ```bash
   npm install
   npm run init-db
   ```
   *(También podés importar manualmente `backend/sql/schema.sql` en MySQL Workbench.)*
4. Iniciar la API REST (escucha en `http://localhost:3001`):
   ```bash
   npm start
   ```
   *(O ejecutar `backend\iniciar_backend.bat`.)*

---

## 🖥️ 2. Ejecutar Frontend JavaFX

Desde `proyecto/`, ejecutar:
```bat
iniciar_app.bat
```
O con Maven:
```bash
mvn javafx:run
```

---

## 🧪 Pruebas

- **Backend**: `cd ../backend && npm test`
- **Frontend**: `mvn test`
