# Induztek Protocolos

Aplicación móvil Android (Kotlin, Jetpack Compose) con backend de microservicios (Spring Boot) para registrar y gestionar protocolos de pruebas eléctricas en terreno de Induztek Ingeniería SpA.

Asignatura: DSY1105 Desarrollo de Aplicaciones Móviles, Duoc UC. Evaluación Parcial 4.

## 1. Nombre del proyecto

Induztek Protocolos

## 2. Integrantes

| Integrante | Rol |
| --- | --- |
| Vicente Bravo | Único integrante: app móvil, microservicios, pruebas y publicación |

## 3. Funcionalidades

La app cubre el flujo de una visita técnica, desde el inicio de sesión hasta la formalización del protocolo.

- **Inicio de sesión con correo y contraseña.** La contraseña se guarda en el servidor con hash PBKDF2WithHmacSHA256 y sal.
- **Recuperación de contraseña:** desde el inicio de sesión se envía un código de 6 dígitos al correo del usuario (válido 15 minutos, máximo 5 intentos) y con él se define una contraseña nueva.
- **Perfil de usuario:** todos los roles pueden ver sus datos, editar nombre, correo y teléfono, y cambiar su contraseña indicando la actual.
- **Cuatro roles con permisos distintos:** técnico de terreno, ingeniero de pruebas, jefe técnico y usuario cliente.
  - El **jefe técnico** registra ingenieros y técnicos (pantalla *Personal*) y gestiona instrumentos.
  - El **ingeniero** es el único que crea visitas y asigna los técnicos, y el único que formaliza, observa o anula protocolos.
  - El **técnico** solo ve y entra a las visitas a las que fue asignado, y registra pruebas en ellas.
- **Barra de navegación inferior** con acceso directo a Inicio y a las secciones de cada rol, sin tener que retroceder pantalla por pantalla.
- **Visitas:** crear una visita (ingeniero), ver su detalle y cerrarla.
- **Protocolos de prueba:** iniciar un protocolo por equipo, registrar condiciones ambientales, adjuntar evidencia fotográfica y cambiar su estado (borrador, registrado en terreno, observado, formalizado, anulado).
- **Pruebas por equipo:** resistencia de aislación, relación de transformación (TTR), resistencia de devanados, resistencia de contactos y operación de relé, con resultado aprobado, observado o rechazado.
- **Catálogo:** instalaciones, equipos (transformador, interruptor, celda de media tensión, cable de poder, relé de protección) e instrumentos.
- **Historial** de protocolos por equipo y **revisión** de protocolos pendientes.
- **Vista de cliente:** el usuario cliente consulta solo los equipos de su empresa.
- **Clima actual desde una API externa (Open-Meteo)** para completar la temperatura y la humedad del protocolo.
- **Dirección del servidor fija en la compilación** (no se muestra en la app); se define con la propiedad de Gradle `urlServidor`.

Arquitectura: la app habla únicamente con el API Gateway, que enruta hacia tres microservicios registrados en Eureka. Cada microservicio tiene su propia base de datos MySQL.

| Componente | Puerto | Función |
| --- | --- | --- |
| eureka-server | 8761 | Registro de servicios |
| usuarios-service | 8081 | Usuarios y autenticación |
| catalogo-service | 8082 | Instalaciones, equipos e instrumentos |
| protocolos-service | 8083 | Visitas, protocolos y pruebas |
| api-gateway | 8080 | Punto de entrada único para la app |

## 4. Endpoints utilizados

### Microservicios propios (vía API Gateway, `http://HOST:8080`)

| Método | Ruta | Descripción |
| --- | --- | --- |
| GET | `/api/usuarios` | Lista usuarios (filtros `rol`, `activos`) |
| GET | `/api/usuarios/{id}` | Obtiene un usuario |
| POST | `/api/usuarios` | Registra un usuario (lo usa el jefe técnico para técnicos e ingenieros) |
| POST | `/api/usuarios/login` | Inicia sesión con correo y contraseña |
| POST | `/api/usuarios/recuperacion/solicitar` | Envía un código de recuperación al correo |
| POST | `/api/usuarios/recuperacion/confirmar` | Cambia la contraseña con el código recibido |
| PUT | `/api/usuarios/{id}/clave` | Cambia la contraseña (exige la actual) |
| PUT | `/api/usuarios/{id}/perfil` | Actualiza nombre, correo y teléfono |
| PUT | `/api/usuarios/{id}` | Actualiza un usuario |
| DELETE | `/api/usuarios/{id}` | Elimina un usuario |
| GET | `/api/instalaciones` | Lista instalaciones (filtro `idCliente`) |
| GET | `/api/instalaciones/{id}` | Obtiene una instalación |
| PUT | `/api/instalaciones/{id}` | Actualiza una instalación |
| DELETE | `/api/instalaciones/{id}` | Elimina una instalación |
| GET | `/api/equipos` | Lista equipos (filtro `idInstalacion`) |
| GET | `/api/equipos/{id}` | Obtiene un equipo |
| POST | `/api/equipos` | Crea un equipo |
| PUT | `/api/equipos/{id}` | Actualiza un equipo |
| DELETE | `/api/equipos/{id}` | Elimina un equipo |
| GET | `/api/instrumentos` | Lista instrumentos |
| GET | `/api/instrumentos/{id}` | Obtiene un instrumento |
| POST | `/api/instrumentos` | Crea un instrumento |
| PUT | `/api/instrumentos/{id}` | Actualiza un instrumento |
| DELETE | `/api/instrumentos/{id}` | Elimina un instrumento |
| GET | `/api/visitas` | Lista visitas |
| GET | `/api/visitas/{id}` | Obtiene una visita |
| POST | `/api/visitas` | Crea una visita |
| PUT | `/api/visitas/{id}/cierre` | Cierra una visita |
| GET | `/api/protocolos` | Lista protocolos (filtros `idVisita`, `idEquipo`, `estado`) |
| GET | `/api/protocolos/{id}` | Obtiene un protocolo |
| GET | `/api/protocolos/{id}/detalle` | Detalle completo de un protocolo |
| GET | `/api/protocolos/equipo/{idEquipo}/detalle` | Historial de protocolos de un equipo |
| POST | `/api/protocolos` | Inicia un protocolo |
| PUT | `/api/protocolos/{id}/ambiente` | Guarda condiciones ambientales |
| PUT | `/api/protocolos/{id}/evidencia` | Guarda evidencia fotográfica |
| GET | `/api/protocolos/{id}/foto` | Obtiene la foto de evidencia |
| PUT | `/api/protocolos/{id}/estado` | Cambia el estado del protocolo |
| POST | `/api/protocolos/{id}/pruebas` | Registra una prueba |
| PUT | `/api/pruebas/{id}/resultado` | Fija el resultado de una prueba |

### Swagger (documentación interactiva)

Cada microservicio publica su propia documentación OpenAPI con Swagger UI (springdoc). Con los servicios levantados:

| Servicio | Swagger UI | JSON OpenAPI |
|---|---|---|
| usuarios-service | http://localhost:8081/swagger-ui.html | http://localhost:8081/v3/api-docs |
| catalogo-service | http://localhost:8082/swagger-ui.html | http://localhost:8082/v3/api-docs |
| protocolos-service | http://localhost:8083/swagger-ui.html | http://localhost:8083/v3/api-docs |

Desde Swagger UI se puede usar **Try it out** para probar cada endpoint (por ejemplo `POST /api/usuarios/login`) sin necesidad de la app. Eureka (estado de los servicios registrados): http://localhost:8761

### API externa

La app consume **Open-Meteo** (https://open-meteo.com), un servicio público de clima que no requiere clave. Se llama con Retrofit, de forma independiente de los microservicios propios, y no escribe ni modifica datos del servidor por sí sola.

| Método | URL | Parámetros |
| --- | --- | --- |
| GET | `https://api.open-meteo.com/v1/forecast` | `latitude`, `longitude`, `current=temperature_2m,relative_humidity_2m` |

Dónde se usa: en la pantalla del protocolo, sección **Condiciones ambientales**, el botón **Obtener clima actual del lugar** consulta el clima en las coordenadas registradas con el GPS del protocolo. La temperatura y la humedad recibidas se muestran en la interfaz y rellenan los campos del formulario, y el técnico puede corregirlas antes de guardar. Si el servicio no responde, la app avisa y permite escribir los valores a mano.

## 5. Pasos para ejecutar

### Requisitos

- MySQL con usuario `root` sin contraseña en el puerto 3306: Laragon, o Docker con `docker run -d --name induztek-mysql -p 3306:3306 -e MYSQL_ALLOW_EMPTY_PASSWORD=yes mysql:8`
- JDK 21
- Visual Studio Code con Extension Pack for Java y Spring Boot Dashboard
- Android Studio, con emulador o teléfono con depuración USB
- Maven, solo para ejecutar `mvn clean verify`

### Backend

1. Iniciar MySQL (en Laragon con **Start All**, o con `docker start induztek-mysql` si se usa Docker). Las bases `induztek_usuarios`, `induztek_catalogo` e `induztek_protocolos` se crean automáticamente, junto con los datos iniciales.
2. Abrir la carpeta de microservicios en Visual Studio Code.
3. El correo de salida para recuperar contraseña ya viene configurado (ver la sección *Correo para recuperar contraseña*).
4. Iniciar los servicios desde Spring Boot Dashboard, en este orden y esperando a que cada uno muestre su puerto:
   1. `eureka-server`
   2. `usuarios-service`
   3. `catalogo-service`
   4. `protocolos-service`
   5. `api-gateway`
5. Comprobar en `http://localhost:8761` que estén registrados los tres servicios.

### Aplicación móvil

1. Abrir la carpeta de la app en Android Studio y esperar la sincronización de Gradle.
2. Ejecutar la app con **Run**.
3. La dirección del servidor no se muestra en la app. Por defecto es `http://10.0.2.2:8080/`, válida para el emulador. Si el backend corre en otro computador o se usa un teléfono físico, agregar en el archivo `gradle.properties` de la carpeta de usuario de Gradle (`C:\Users\USUARIO\.gradle\gradle.properties`) la línea `urlServidor=http://IP_DEL_SERVIDOR:8080/` (misma red Wi-Fi, puerto 8080 permitido en el firewall) y volver a ejecutar la app con **Run**.
4. Iniciar sesión con una cuenta de prueba:

| Correo | Contraseña |
| --- | --- |
| `acontreras@induztek.ejemplo` | `Induztek2026` |

Todas las cuentas de prueba usan esa contraseña inicial.

### Correo para recuperar contraseña

El servicio `usuarios-service` envía el código de recuperación por SMTP usando una cuenta de Gmail creada solo para este proyecto. Sus datos ya vienen en el archivo `usuarios-service/correo-local.properties`, por lo que no hace falta configurar nada adicional.

Si se prefiere otra cuenta, se pueden reemplazar los valores de ese archivo (`spring.mail.username`, `spring.mail.password` y `correo.remitente`) con una contraseña de aplicación de Google, o definir las variables de entorno `MAIL_USUARIO` y `MAIL_CLAVE` antes de iniciar VS Code.

Los usuarios de prueba tienen correos de ejemplo (`@induztek.ejemplo`). Para probar la recuperación con un correo real, iniciar sesión con ese usuario y cambiar su correo en **Perfil**.

### Pruebas

- App: `./gradlew testDebugUnitTest` (en Windows, `.\gradlew testDebugUnitTest`).
- Microservicios: `mvn clean verify` dentro de cada servicio. El informe de cobertura JaCoCo queda en `target/site/jacoco/index.html`.

### Generar el APK y el AAB firmados

```
.\gradlew assembleRelease bundleRelease
```

Salida: `app/build/outputs/apk/release/app-release.apk` y `app/build/outputs/bundle/release/app-release.aab`. La firma usa `keystore/induztek-release.jks`, alias `induztek`.

## 6. Captura del APK firmado y del .jks

![APK firmado y archivo .jks](docs/apk-firmado-y-jks.png)

Archivos de la carpeta `firma`: `InduztekProtocolos.apk`, `InduztekProtocolos.aab` e `InduztekProtocolos.jks`.

Datos de la firma: archivo `keystore/induztek-release.jks`, alias `induztek`.

## Planificación y control de versiones

- Tablero de Trello: https://trello.com/b/Ow5wgYTS/desarrollo-de-aplicaciones-final
- Repositorio de la app móvil: https://github.com/vicbravoe/App-InduztekProtocolos-Final
- Repositorio de los microservicios: https://github.com/vicbravoe/MS-InduztekProtocolos-Final

Este mismo README está en ambos repositorios. El repositorio de la app contiene la aplicación móvil y la carpeta `firma`; el de microservicios contiene los cinco servicios del backend.