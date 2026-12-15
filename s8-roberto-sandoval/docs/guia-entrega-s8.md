# Guía Práctica de Cierre — Semana 8 (CDY2204)

## 1. Despliegue en EC2 y Cambio de URLs
1. Levanta o actualiza tu instancia EC2 en AWS Academy y verifica que Docker y Docker Compose estén activos.
2. Ejecuta el workflow de GitHub Actions o levanta `docker-compose.yml` en EC2 con las variables de AWS S3, RabbitMQ, Oracle Cloud y Azure AD B2C.
3. Cambia `{{baseUrl}}` en Postman y las URLs de integración del API Gateway hacia la IP/DNS pública del EC2 (o la URL de invocación del API Gateway que apunta al EC2).

## 2. Azure AD B2C (2 Roles) y API Gateway (AWS Academy)
1. Asegúrate de que el flujo de usuario emita `extension_consultaRole` con los 2 roles definidos (uno para descargar tickets y otro para el resto de endpoints).
2. En API Gateway (HTTP API en AWS Academy), registra todos los endpoints del backend y asocia el autorizador JWT con el `issuer` (`/tfp/...` en minúsculas) y `audience`.
3. Captura en Postman:
   - Token con rol de operación (`200/201` en crear/S3/modificar/eliminar/estadísticas/consumo Oracle; `403` en descargar si el rol es exclusivo).
   - Token con rol de descarga (`200` en `/api/tickets/download`; `403` en el resto de endpoints).
   - Petición sin token (`401 Unauthorized`).

## 3. Documentación Word (.zip/.rar), GitHub y Video en Teams
1. Pega el paso a paso de API Gateway en AWS Academy, Azure AD B2C y las capturas de Postman en un documento Word (`.docx`) y comprímelo en `.zip` o `.rar`.
2. Sube el proyecto a GitHub y deja listo el enlace del repositorio.
3. Graba una reunión en Teams con tu grupo de **5 a 10 minutos**, mostrando en vivo Docker/RabbitMQ, endpoints en Postman con ambos roles, archivos en S3 y filas en la nueva tabla de Oracle Cloud (`TICKETS_COLA_S8`).
