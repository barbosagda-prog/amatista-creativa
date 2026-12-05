# Informe QA — Amatista Creativa (tienda e-commerce)

**Versión:** v1.0.0  **Fecha:** ____  **Responsable:** Diego Andrés Barbosa González
**Repositorio:** https://github.com/barbosagda-prog/amatista-creativa
**Despliegue:** https://________.onrender.com  **Release:** https://github.com/barbosagda-prog/amatista-creativa/releases/tag/v1.0.0

> Regla: cada resultado de este informe debe tener un archivo de evidencia en `evidencias/`. Lo que no tenga evidencia se marca "No verificado".

## 1. Resumen
| Indicador | Valor | Evidencia |
|---|---|---|
| Compilación (`./mvnw clean verify`) | ☐ BUILD SUCCESS | evidencias/01-build.log |
| Pruebas automatizadas | ___ ejecutadas / ___ fallidas | evidencias/02-tests.log, target/surefire-reports |
| Cobertura de líneas (JaCoCo) | ___ % global · ___ % service · ___ % controller | evidencias/jacoco/index.html |
| Pruebas de humo en local | ___ PASS / ___ FAIL | evidencias/smoke-local.txt |
| Pruebas de humo en producción | ___ PASS / ___ FAIL | evidencias/smoke-prod.txt |
| Demostración Docker | ☐ realizada | evidencias/docker-demo.mp4 |
| Tag | ☐ v1.0.0 publicado | enlace del release |

## 2. Alcance y entorno
- Stack: Spring Boot 4.1.1, Java 21, Maven, Thymeleaf, Spring Security, MongoDB.
- Local: Windows/Mac/Linux ____, JDK ____, Docker ____.
- Producción: Render (Docker) + MongoDB Atlas M0.
- **Dentro del alcance:** catálogo, API `GET /api/products`, `POST /api/orders`, login y panel admin (CRUD de productos), seguridad de rutas.
- **Fuera del alcance:** pruebas de carga, pasarela de pago (no existe), correo (no configurado).
- Nota: el CRUD de productos es del **panel admin (MVC con formularios)**; la **API pública** solo expone `GET /api/products` y `POST /api/orders`.

## 3. Compilación
Pega el fragmento final del log (`BUILD SUCCESS`, tiempo, fecha) y la captura.

## 4. Pruebas automatizadas
| Clase de prueba | Casos | Resultado |
|---|---|---|
| OrderServiceTest | 5 | ___ |
| ProductServiceTest | 2 | ___ |
| AdminProductServiceTest | 7 | ___ |
| ProductApiControllerTest | 2 | ___ |
| OrderControllerTest | 7 | ___ |
| SecurityConfigTest | 4 | ___ |
| TiendaApplicationTests (contexto, requiere MongoDB) | 1 | ___ |

### Cobertura (JaCoCo)
| Paquete | Líneas cubiertas | % |
|---|---|---|
| service | ___ | ___ |
| controller | ___ | ___ |
| config | ___ | ___ |
| dto / model | ___ | ___ |

Clases sin pruebas y justificación: `ImageStorageService` (escritura en disco), `DataInitializer` (carga inicial), ____.

## 5. Matriz de casos (local y producción)
| ID | Caso | Entrada | Esperado | Local | Producción | Evidencia |
|---|---|---|---|---|---|---|
| CP-01 | Catálogo | GET / | 200 | ___ | ___ | |
| CP-02 | Checkout | GET /checkout | 200 | ___ | ___ | |
| CP-03 | Login | GET /login | 200 | ___ | ___ | |
| CP-04 | Listar productos | GET /api/products | 200 + JSON | ___ | ___ | |
| CP-05 | Pedido válido | POST /api/orders | 201 + id/code/total | ___ | ___ | |
| CP-06 | Pedido vacío | POST /api/orders `{}` | 400 | ___ | ___ | |
| CP-07 | Producto inexistente | POST /api/orders | 400 | ___ | ___ | |
| CP-08 | Admin sin sesión | GET /admin | 302 → /login | ___ | ___ | |
| CP-09 | Admin productos sin sesión | GET /admin/products | 302 → /login | ___ | ___ | |
| CP-10 | Login admin correcto | formulario /login | acceso a /admin | ___ | ___ | |
| CP-11 | Crear producto (admin) | formulario | aparece en catálogo | ___ | ___ | |
| CP-12 | Ocultar producto (admin) | botón | desaparece de /api/products | ___ | ___ | |
| CP-13 | Pedido en MongoDB | tras CP-05 | documento en `orders` con `items` embebidos | ___ | ___ | |

## 6. Docker
Comandos ejecutados, salida de `docker compose ps`, captura de la tienda en `localhost:8080` y del pedido en `mongosh`. Enlace al video.

## 7. Defectos y limitaciones
| ID | Descripción | Severidad | Estado |
|---|---|---|---|
| D-01 | Imágenes subidas por el admin se guardan en disco local; en Render gratuito se pierden al reiniciar | Media | Conocida |
| D-02 | Arranque en frío (~1 min) en el plan gratuito | Baja | Conocida |
| D-03 | | | |

## 8. Conclusión
___ de ___ casos pasaron. Veredicto: ☐ Aprobado ☐ Aprobado con observaciones ☐ Rechazado.
