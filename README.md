# 🏋️‍♂️ Sistema de Gestión de Gimnasio - Backend

Sistema completo para la gestión de un gimnasio desarrollado con **Spring Boot 3.2.0** que incluye autenticación JWT, control de usuarios, membresías, asistencias y pagos.

## 🚀 Características Principales

- **Autenticación y Autorización**: Sistema JWT con roles (Administrador/Cliente)
- **Gestión de Usuarios**: CRUD completo con diferentes niveles de acceso
- **Control de Membresías**: Gestión de planes y precios
- **Sistema de Asistencias**: Registro automático de entrada/salida
- **Gestión de Pagos**: Procesamiento y seguimiento de pagos
- **Documentación API**: Swagger/OpenAPI integrado
- **Seguridad**: Spring Security con encriptación BCrypt

## 🛠️ Tecnologías Utilizadas

- **Java 17**
- **Spring Boot 3.2.0**
- **Spring Security 6**
- **Spring Data JPA**
- **JWT (JSON Web Tokens)**
- **PostgreSQL**
- **Swagger/OpenAPI 3**
- **Maven**
- **Lombok**

## 📋 Requisitos Previos

- Java 17 o superior
- PostgreSQL 12 o superior
- Maven 3.6 o superior

## ⚙️ Configuración

### 1. Base de Datos

Crear una base de datos PostgreSQL llamada `gympage`:

```sql
CREATE DATABASE gympage;
```

Las tablas se crean al iniciar la aplicación, y los datos iniciales los carga `DataInitializer`.

### 2. Configuración de la Aplicación

La configuración se lee del archivo `.env` en la raíz del proyecto, que Git ignora. Créalo a partir del ejemplo y completa los valores:

```powershell
Copy-Item .env.example .env
```

Arranca la aplicación desde la raíz del proyecto para que encuentre el archivo. Si una variable también está definida en el sistema, esa tiene prioridad.

| Variable | Valor por defecto |
|----------|-------------------|
| `DB_URL` | `jdbc:postgresql://localhost:5432/gympage` |
| `DB_USERNAME` | `postgres` |
| `DB_PASSWORD` | (vacío) |
| `JWT_SECRET` | **Obligatoria.** Al menos 64 caracteres aleatorios |
| `ADMIN_EMAIL` | `admin@gimnasio.com` |
| `ADMIN_PASSWORD` | Sin valor. Al menos 12 caracteres; necesaria para crear el administrador |

Para generar un valor para `JWT_SECRET` y pegarlo en el `.env`:

```powershell
$b = New-Object byte[] 64; [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

### 3. Instalación y Ejecución

```bash
# Clonar el repositorio
git clone <url-del-repositorio>
cd backend_PageGym

# Instalar dependencias
mvn clean install

# Ejecutar la aplicación
mvn spring-boot:run
```

La aplicación estará disponible en: `http://localhost:8080/api`

## 📚 Documentación de la API

### Swagger UI
Accede a la documentación interactiva en: `http://localhost:8080/api/swagger-ui.html`

### Administrador inicial

No hay contraseñas por defecto. Al iniciar, si no existe un usuario con el email `ADMIN_EMAIL`, se crea el administrador con la contraseña `ADMIN_PASSWORD`.

Si la base de datos tiene la cuenta creada por una versión anterior con su contraseña por defecto, se reemplaza por `ADMIN_PASSWORD`. Si la variable no está definida, la aplicación no arranca.

## 🔐 Autenticación

### Login
```http
POST /api/auth/login
Content-Type: application/json

{
  "email": "admin@gimnasio.com",
  "password": "<tu ADMIN_PASSWORD>"
}
```

### Respuesta
```json
{
  "token": "eyJhbGciOiJIUzUxMiJ9...",
  "tipo": "Bearer",
  "idUsuario": 1,
  "nombres": "Administrador",
  "apellidos": "Sistema",
  "email": "admin@gimnasio.com",
  "rol": "ADMINISTRADOR",
  "membresia": null
}
```

### Uso del Token
Incluir en el header de las peticiones:
```
Authorization: Bearer <token>
```

### Registro de clientes
```http
POST /api/auth/registro
Content-Type: application/json

{
  "nombres": "Ana",
  "apellidos": "Pérez",
  "email": "ana@ejemplo.com",
  "password": "<mínimo 8 caracteres>"
}
```

Es público y siempre crea una cuenta de cliente. Responde `201` con los datos del usuario; después se inicia sesión con `/api/auth/login`. Los errores de validación se devuelven como texto con el prefijo `Error:`.

## 📖 Endpoints Principales

### 👥 Usuarios
- `GET /api/usuarios` - Listar usuarios (Admin)
- `POST /api/usuarios` - Crear usuario (Admin)
- `PUT /api/usuarios/{id}` - Actualizar usuario
- `DELETE /api/usuarios/{id}` - Eliminar usuario (Admin)
- `GET /api/usuarios/rol/{rolDesc}` - Usuarios por rol (Admin)

### 💳 Membresías
- `GET /api/membresias` - Listar membresías (Público)
- `POST /api/membresias` - Crear membresía (Admin)
- `PUT /api/membresias/{id}` - Actualizar membresía (Admin)
- `DELETE /api/membresias/{id}` - Eliminar membresía (Admin)
- `GET /api/membresias/precio-rango` - Filtrar por precio

### 📊 Asistencias
- `POST /api/asistencias/entrada` - Registrar entrada
- `POST /api/asistencias/salida` - Registrar salida
- `POST /api/asistencias/procesar` - Auto-detectar entrada/salida
- `GET /api/asistencias/usuario/{id}` - Asistencias por usuario
- `GET /api/asistencias/hoy` - Asistencias del día (Admin)

### 💰 Pagos
- `POST /api/pagos/solicitar` - Enviar transferencia con comprobante (Cliente)
- `POST /api/pagos/procesar` - Registrar un cobro ya aprobado (Admin)
- `GET /api/pagos` - Todos los pagos (Admin)
- `GET /api/pagos/{id}/comprobante` - Ver comprobante (Admin o dueño)
- `GET /api/pagos/usuario/{id}/vigencia` - Plan activo y vencimiento
- `GET /api/pagos/usuario/{id}` - Pagos por usuario
- `GET /api/pagos/ingresos` - Total ingresos (Admin)
- `PUT /api/pagos/{id}/estado` - Actualizar estado (Admin)

### 🔑 Roles
- `GET /api/roles` - Listar roles (Admin)
- `GET /api/roles/activos` - Roles activos (Admin)

## 🏗️ Estructura del Proyecto

```
src/main/java/com/gym/
├── config/           # Configuraciones (Security, Swagger)
├── controller/       # Controladores REST
├── dto/             # Data Transfer Objects
├── entity/          # Entidades JPA
├── repository/      # Repositorios JPA
├── security/        # Configuración JWT y Security
├── service/         # Lógica de negocio
└── GymManagementApplication.java
```

## 🔒 Niveles de Acceso

### Administrador
- Gestión completa de usuarios
- Gestión de membresías
- Visualización de todas las asistencias
- Reportes de pagos e ingresos
- Gestión de roles

### Cliente
- Ver y actualizar su perfil
- Registrar entrada/salida al gimnasio
- Ver sus asistencias
- Procesar pagos de membresías
- Ver sus pagos

## 🚦 Estados y Flujos

### Asistencias
1. **Entrada**: Usuario registra entrada al gimnasio
2. **Salida**: Usuario registra salida del gimnasio
3. **Auto-detección**: Sistema detecta automáticamente si debe registrar entrada o salida

### Pagos
| Estado | Significado | Puede pasar a |
|--------|-------------|---------------|
| `PENDIENTE` | Esperando revisión del administrador | `COMPLETADO`, `RECHAZADO`, `CANCELADO` |
| `COMPLETADO` | Aprobado, con fecha de inicio y vencimiento | `CANCELADO` |
| `RECHAZADO` | Rechazado, con motivo | (final) |
| `CANCELADO` | Anulado, sin vigencia | (final) |

1. El cliente envía `POST /api/pagos/solicitar` como `multipart/form-data` con `membresiaId` y `comprobante` (JPG, PNG, WEBP o PDF, hasta 5 MB). Solo puede tener un pago pendiente.
2. El administrador revisa el comprobante y usa `PUT /api/pagos/{id}/estado?estado=COMPLETADO`, o `?estado=RECHAZADO&motivo=...`.
3. El plan corre desde el día de la aprobación, con el primer y último día incluidos. Si el cliente ya tiene días pagados, el nuevo período empieza cuando termina el anterior.
4. Anular un pago no cambia las fechas de los períodos posteriores.

El monto se guarda al registrar el pago. Los comprobantes se almacenan en la base de datos. Las fechas usan la zona horaria `America/Asuncion` (variable `APP_ZONA_HORARIA`). Para saber si un cliente está al día usa `/vigencia`; el campo `membresia` del usuario no vence por sí solo.

## 🧪 Testing

```bash
# Ejecutar tests
mvn test

# Ejecutar tests con cobertura
mvn test jacoco:report
```

## 📝 Logs

Los logs se configuran en `application.yml` y incluyen:
- Consultas SQL (modo DEBUG)
- Seguridad Spring Security
- Logs de la aplicación

## 🤝 Contribución

1. Fork el proyecto
2. Crear una rama para tu feature (`git checkout -b feature/AmazingFeature`)
3. Commit tus cambios (`git commit -m 'Add some AmazingFeature'`)
4. Push a la rama (`git push origin feature/AmazingFeature`)
5. Abrir un Pull Request

## 📄 Licencia

Este proyecto está bajo la Licencia MIT - ver el archivo [LICENSE.md](LICENSE.md) para detalles.

## 📞 Soporte

Para soporte técnico o consultas:
- Email: desarrollo@gimnasio.com
- Documentación: `http://localhost:8080/swagger-ui.html`

---

**Desarrollado con ❤️ para la gestión eficiente de gimnasios**
