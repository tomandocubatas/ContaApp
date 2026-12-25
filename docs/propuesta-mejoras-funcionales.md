# ContaApp: analisis funcional y 220 propuestas

## Resumen ejecutivo

ContaApp ya es una aplicacion de consulta bastante completa, pero su cobertura es mucho menor que la de ContMovApp. La oportunidad principal no es anadir mas tarjetas: es conectar decisiones y tareas concretas con datos que el backend ya calcula.

Recomiendo este orden: corregir coherencia y contratos; mejorar consulta y navegacion; incorporar presupuestos, ahorro, avisos y documentos; ampliar analisis de deuda y alquileres. La edicion financiera desde Android debe decidirse aparte, porque hoy el proyecto se define como cliente de solo lectura.

Este documento contiene **220 propuestas diferenciadas**, en 22 bloques de 10. No son 220 fallos confirmados ni un compromiso de implementacion. Incluye mejoras de funciones existentes, nuevas integraciones y ampliaciones opcionales.

Distribucion: **38 locales en Android, 167 integraciones con API existentes, 5 con capacidad adicional de backend/integracion y 10 de edicion opcional**. Por prioridad: 2 P0, 123 P1, 86 P2 y 9 P3. Las prioridades son relativas dentro de cada bloque; hay que seleccionar una tanda, no iniciar 123 trabajos a la vez.

## Alcance y limites

- Base revisada: ContaApp **0.25.0**, commit `d6545d9`; ContMovApp, commit `6c16758` **mas los cambios locales presentes durante la lectura**. El backend tiene trabajo previo sin confirmar: no lo he modificado ni descartado.
- Se consultaron las dos memorias del proyecto y los grafos `CONTAAPP` y `CONTMOVAPP`. Se contrastaron los routers y los principales flujos con el codigo local, que prevalece sobre el grafo.
- Se inventariaron **todas las declaraciones estaticas de rutas alcanzables desde `backend/src/routes/index.ts`**, montado bajo `/api` en `server.ts`. La extraccion utiliza el AST de TypeScript, no una lista inventada ni solo OpenAPI.
- Resultado final: **381 registros metodo/ruta**, en **36 ficheros** y **35 prefijos de primer nivel**. Son 162 GET, 114 POST, 52 DELETE, 42 PUT, 10 PATCH y 1 ALL. Incluyen alias de movimientos; ALL es el rechazo de metodos de MCP. No equivalen a 381 capacidades de negocio independientes. Durante la revision se anadio localmente `POST documents/read-ticket`; se regenero el inventario sin modificar esos cambios ajenos.
- Se revisaron las 12 superficies principales de Android, el repositorio de red, el estado compartido, exportacion, privacidad y carga/cache. No se recorrio visualmente cada pantalla en un dispositivo en esta sesion.
- No se ha iniciado sesion, probado MFA, consultado datos reales ni ejecutado peticiones de escritura en produccion. La existencia de una ruta no demuestra su funcionamiento desplegado, sus permisos efectivos o la integridad de todos sus campos.
- Esto es analisis funcional de producto, no una auditoria exhaustiva de seguridad, rendimiento o cada linea de los handlers. Las propuestas requieren contrastar DTO y reglas de negocio al implementarlas.
- No se han cambiado funciones de Android ni del backend, no se ha generado otra APK y no se han convertido las propuestas en tareas aprobadas.

## Lo que ya existe

No se propone como novedad el login TOTP, desbloqueo biometrico, modo oscuro, color dinamico, privacidad global, cache, widget, refresco manual, filtros basicos, CSV local, agrupacion diaria, detalle inferior de movimientos, desglose de partes, seleccion de puntos en graficas o calendario mensual: ya aparecen en el codigo actual.

| Superficie actual | Capacidades comprobadas en codigo | Oportunidad concreta |
| --- | --- | --- |
| Acceso | Servidor configurable, prueba de conexion, email/password, reto TOTP | Recuperacion, passkeys, estado de seguridad y gestion de sesiones |
| Bloqueo | Puerta biometrica y estado de sesion | Politica de bloqueo al volver y revelado temporal |
| Inicio | Periodo, saldo, prioridades, metricas, resumen, grafica, categorias y movimientos | Aprovechar `dashboard/overview` y separar realidad de previsiones |
| Movimientos | Texto, tipo, revisado, cuenta, categoria, fechas, importe, duplicados, vinculados y filtro local guardado | Paginacion completa, multifiltros, contexto remoto y exportacion completa |
| Cuentas | Busqueda, banco, saldo positivo/negativo, agrupacion y detalle | Monedas, conciliacion, evolucion y cobertura real del historial |
| Graficas | Resumen, categorias, tendencias, deuda y alquileres; periodo y modos | Comparativas reales, desglose por cuenta/categoria y navegacion al dato |
| Agenda | Mes, dia, totales, lista y detalle de evento | Ano, filtros, origen, cobros parciales y previsiones |
| Deuda | Resumen, detalle, proximo pago, calendario y filtros | Cuadros completos, ratio, costes y simulaciones |
| Seguros | Listado, detalle, vencimientos, coberturas y calendario | Alinear rutas; siniestros, ofertas y solapamientos |
| Alquileres | Ano, resumen, cashflow, meses y propiedades | Detalle realmente por inmueble, contratos y libro de rentas |
| Mas | Navegacion y busqueda limitada a cache | Resultados completos, destinos exactos e historial de navegacion |
| Ajustes y widget | Tema, privacidad por defecto, TTL, cache por seccion, CSV local, aviso local y resumen de widget | Exportacion segura, configuracion nativa y diagnostico util |

## Inventario de API y cobertura movil

Todas las rutas individuales, metodos, handlers abreviados y lineas de origen estan en [inventario-api.csv](inventario-api.csv). Los recuentos siguientes son registros de enrutamiento, no operaciones distintas. La cobertura se refiere a llamadas encontradas en ContaApp, no a una prueba en produccion.

| Prefijo bajo `/api` | Registros | Cobertura y oportunidad |
| --- | ---: | --- |
| `/health` | 1 | Prueba de servidor existente |
| `/auth` | 28 | Login, refresh y TOTP integrados; permisos, sesiones, passkeys y gestion de seguridad no expuestos en pantallas propias |
| `/accounts` | 3 | Saldos y evolucion usados; ampliar historico y monedas |
| `/banks` | 19 | Incluye bancos, cuentas anidadas y alias de movimientos; no hay gestion nativa |
| `/movements` | 8 | Ruta alternativa de movimientos; no usar para duplicar resultados del global |
| `/movements-global` | 44 | Listado integrado; faltan contexto, resumen remoto, exportacion, etiquetas, vistas, compartidos y devoluciones |
| `/categories` | 7 | Catalogo utilizado; jerarquia y reglas poco aprovechadas |
| `/category-rules` | 9 | Sin pantalla; reglas, auditoria y similares disponibles |
| `/dashboard` | 8 | Summary e historicos usados; overview y filtros pendientes ofrecen mucho mas |
| `/calendar` | 12 | Solo consulta mensual integrada; ano, confirmaciones, cambios y feed disponibles |
| `/calendar-feed` | 1 | ICS privado; tratar su direccion como credencial |
| `/loans` | 23 | Summary y debt-detail usados; coste, ratio, plan, simulaciones y exportacion disponibles |
| `/financings` | 15 | Summary y debt-detail usados; cuadros, vencidas, vinculados y evolucion individual disponibles |
| `/properties` | 20 | Resumen mensual implementado en repositorio, pero no conectado al dialogo de inmueble; comparar, fiscalidad e incidencias disponibles |
| `/rentals` | 7 | Summary, propiedades, cashflow y categorias integrados; comparacion anual, estacionalidad y ranking sin pantalla dedicada |
| `/rental-contracts` | 14 | Sin pantalla nativa; contratos, ledger, revisiones y recibos |
| `/insurances` | 21 | All, detail y cobertura usados; otras tres rutas solicitadas por Android no se declaran en este router local |
| `/budgets` | 11 | Sin modulo nativo; presupuestos, historial, propuestas y comparacion |
| `/savings` | 12 | Sin modulo nativo; objetivos, emergencia y gastos anuales |
| `/documents` | 14 | Sin modulo nativo; catalogo, entidades, faltantes, descargas, archivo y lectura de ticket recien anadida |
| `/notifications` | 14 | No confundir con el aviso local de Android; bandeja, resumen semanal y preferencias remotas disponibles |
| `/insights` | 9 | Sin modulo nativo; suscripciones, senales, previsiones, salud, consultas e ideas |
| `/reports` | 19 | Sin informes nativos; cierre, conciliacion, ano, informes personalizados y PDF |
| `/imports` | 10 | Sin pantalla; lotes, historial, preview y aplicacion |
| `/automations` | 7 | Sin pantalla; reglas, estado y logs |
| `/fx` | 5 | Sin integracion; patrimonio multimoneda y cambios |
| `/integrity` | 2 | Sin pantalla; revision y reparacion |
| `/onboarding` | 4 | Sin asistente sincronizado; estado y datos de ejemplo |
| `/settings` | 10 | Rutas de IA; no equivalen a los ajustes locales de Android |
| `/scheduled-jobs` | 8 | Administracion: no incluir en navegacion familiar normal |
| `/email-config` | 3 | Administracion de correo: mantener fuera del cliente de consulta |
| `/status` | 1 | Estado administrativo; solo mostrar si el permiso lo autoriza |
| `/admin` | 7 | Backup/restore: no trasladar restauraciones destructivas al movil por defecto |
| `/mcp` | 2 | POST mas ALL de rechazo; no es una API de chatbot Android |
| `/mcp-token` | 3 | Gestion de credencial MCP; no distribuirla ni mostrarla como dato financiero |

## Observaciones prioritarias

1. **Contratos de seguros desalineados, confirmado en codigo local.** `ContaRepository` solicita `insurances/summary`, `insurances/expiring-soon` y `insurances/renewal-calendar`. El router revisado no declara esas rutas; `/:id` puede capturarlas como identificadores, asi que no se debe asumir simplemente un 404. Hay que comprobar el despliegue y decidir si se adapta Android o se restaura compatibilidad. `loadHomePayload` exige el resumen de seguros: un error puede afectar a toda la carga principal.
2. **Detalle de alquiler con contexto incorrecto, confirmado en codigo.** `RentalPropertyDetailDialog` recibe `state.rentalMonths`, que procede de cashflow global. Existe `rentalPropertyMonths(token, propertyId, year)`, pero no se usa en ese flujo. Mejor/peor mes del dialogo puede corresponder al conjunto de propiedades.
3. **Movimientos limitados, confirmado como limite de implementacion.** Se solicitan como maximo 10 paginas de 100; el backend admite hasta 100 por pagina. No implica que hoy falten datos de tu usuario, pero si hay mas resultados el listado no es todo el historico. El CSV local solo exporta `uiState.movements`.
4. **Contexto compartido, riesgo funcional a verificar en ejecucion.** Inicio y Graficas llaman a `loadHome`; movimientos, graficas y alquileres comparten partes de `ContaUiState`. Al cambiar periodos puede ser dificil saber a que filtro corresponde cada bloque. No doy por demostrado un fallo de concurrencia sin reproducirlo.
5. **Busqueda global acotada, confirmado.** Busca solo en cache y aplica limites por entidad; la lista final muestra ocho resultados. Es util como acceso rapido, no como buscador exhaustivo del servidor.
6. **Divisas no resueltas de extremo a extremo.** Hay moneda en cuentas/eventos y `fx/wealth` en el backend, mientras gran parte de la presentacion usa formateadores centrados en euros. Antes de sumar posiciones de distintas monedas hay que mostrar conversiones y tipos disponibles.

Fuentes principales: [repositorio Android](../app/src/main/java/com/contaapp/android/data/ContaRepository.kt), [estado y carga](../app/src/main/java/com/contaapp/android/MainViewModel.kt), [pantalla alquileres](../app/src/main/java/com/contaapp/android/ui/screens/RentalsScreen.kt), [router seguros](../../contmovapp/backend/src/features/insurances/routes/insurance.router.ts), [montaje API](../../contmovapp/backend/src/routes/index.ts).

## Como leer las propuestas

- **P0:** corregir incoherencia bloqueante o financiera antes de crecer. **P1:** alto valor para uso frecuente. **P2:** segunda tanda. **P3:** especializada o exploratoria.
- **A:** Android/local, con datos ya integrados; no requiere nueva ruta de negocio. **I:** integrar una ruta existente no aprovechada, ampliar DTO o sus parametros. No garantiza compatibilidad inmediata.
- **B:** necesita contrato/capacidad adicional en backend, o una integracion externa todavia no demostrada. **O:** operacion remota que cambia datos o configuracion; requiere aprobar la ampliacion del alcance de solo lectura. Las operaciones de acceso y cierre de sesion son excepciones operativas normales.
- **S/M/L/XL:** esfuerzo relativo, no presupuesto: S localizado, M flujo o pantalla, L modulo o coordinacion transversal, XL nueva integracion relevante. No sumar tallas como si fueran dias.
- **Base** indica ruta relativa a `/api`, parametro o componente actual. Un POST de calculo o generacion de documento no se considera automaticamente edicion financiera; revisar sus efectos al integrar.
- Las mejoras derivadas de consultas GET tampoco significan ausencia absoluta de efectos: por ejemplo, listar presupuestos invoca `rollover` en el controlador actual. Debe documentarse el comportamiento real.

## 01. Coherencia y fiabilidad financiera

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M001 | Restablecer el resumen de seguros con contrato compatible, para que Inicio no dependa de una ruta inexistente en la version local revisada. | P0 | I / M | `insurances/all`, `composition`; cliente `insurances/summary` |
| M002 | Construir el calendario de renovaciones desde fechas reales de polizas o un contrato acordado, evitando un calendario vacio por incompatibilidad. | P1 | I / M | `insurances/all`; cliente `renewal-calendar` |
| M003 | Resolver el fallback de seguros proximos a vencer sin depender de `expiring-soon`, distinguiendo listado parcial de listado completo. | P1 | I / S | `insurances/all`; `expiringInsurances()` |
| M004 | Cargar meses de la propiedad seleccionada y ano correcto en su detalle, en lugar de reutilizar meses globales. | P0 | I / M | `properties/:id/monthly-summary` |
| M005 | Mostrar total disponible, limite alcanzado y boton de continuar en movimientos; no dar una muestra como historico completo. | P1 | I / M | `movements-global`, `pagination`; limite local de 10 paginas |
| M006 | Obtener el total de una busqueda con agregacion remota de sus filtros, aunque no esten descargadas todas las paginas. | P1 | I / M | `movements-global/summary` |
| M007 | Conservar periodos y resultados independientes para Inicio, Graficas y Alquileres, mostrando el filtro efectivo de cada bloque. | P1 | A / L | `ContaUiState`, `loadHome` |
| M008 | Formatear cada importe con su moneda real; impedir sumas de monedas heterogeneas sin conversion explicita. | P1 | I / L | Moneda de cuentas/eventos; `fx/wealth` |
| M009 | Al fallar un refresco filtrado, mantener solo un snapshot del mismo contexto o avisar de que se muestra otro periodo. | P1 | A / M | Fallback `snapshotStore.load()` en `loadHome` |
| M010 | Cargar secciones financieras de forma independiente para que un fallo en seguros/deuda no quite saldos y actividad disponibles. | P1 | A / L | `loadHomePayload`, estados de carga por modulo |

## 02. Inicio orientado a decisiones

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M011 | Mostrar cuanto queda para gastar este mes despues de obligaciones pendientes, separado del saldo bancario. | P1 | I / M | `dashboard/overview`, `spend` |
| M012 | Mostrar ritmo diario disponible hasta fin de mes para decidir compras sin interpretar varias tarjetas. | P1 | I / S | `dashboard/overview`, `spend`, `daysLeft` |
| M013 | Comparar el ritmo real del mes con el avance del calendario, sin comparar un mes parcial con otro completo. | P1 | I / M | `dashboard/overview`, `month` |
| M014 | Abrir desde la prioridad de pendientes la lista real de movimientos sin revisar del servidor. | P1 | I / M | `dashboard/pending-movements?kind=unreviewed` |
| M015 | Incorporar una prioridad separada de movimientos sin categoria, con su lista completa. | P1 | I / M | `dashboard/pending-movements?kind=uncategorized` |
| M016 | Mostrar devoluciones que siguen pendientes y enlazar con la compra que las origino. | P1 | I / M | `dashboard/overview`, `todo.refunds` |
| M017 | Mostrar proximos contratos de alquiler que vencen, sin mezclarlos con recibos de seguros. | P2 | I / M | `dashboard/overview`, `todo.contracts` |
| M018 | Ofrecer una vista anual compacta de meses buenos y malos desde Inicio. | P2 | I / M | `dashboard/overview`, `year` |
| M019 | Permitir ordenar y ocultar bloques de Inicio mediante preferencias locales, sin obligar a cambiar el dashboard web. | P2 | A / M | `HomeScreen`, preferencias locales |
| M020 | Mostrar una explicacion del origen de cada KPI: cuentas incluidas, periodo, transferencias y datos pendientes. | P1 | I / M | `dashboard/summary`, `overview`, reglas backend |

## 03. Periodos y graficas

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M021 | Comparar con el periodo anterior equivalente y mostrar variacion absoluta y porcentual. | P1 | I / M | `dashboard/summary?compare=previous` |
| M022 | Comparar el mismo periodo del ano anterior para detectar estacionalidad. | P1 | I / M | `dashboard/summary?compare=last_year` |
| M023 | Incorporar comparacion con la media historica del backend, mostrando la base temporal disponible. | P2 | I / M | `dashboard/summary?compare=average` |
| M024 | Filtrar las graficas por banco, cuenta y moneda, no solo por fechas. | P1 | I / M | Filtros de `dashboard.validator.ts` |
| M025 | Consultar la evolucion de una categoria concreta sin sumar todas las categorias en una sola curva. | P1 | I / M | `dashboard/category-history?categoryId=...` |
| M026 | Al tocar un dia o mes de la grafica, abrir sus movimientos con el intervalo aplicado. | P1 | I / M | Serie financiera + `movements-global` |
| M027 | Mostrar dos series separadas de ingresos y gastos con una leyenda seleccionable, ademas del neto existente. | P2 | A / M | `ChartsSnapshot.financialSeries` |
| M028 | Ofrecer una tabla accesible de todos los puntos y sus fechas, complementaria a seleccionar puntos por gesto. | P2 | A / M | `FinancialSeriesPoint`, `ChartsScreen` |
| M029 | Calcular y explicar tasa de ahorro del periodo, indicando no aplicable cuando no hay ingresos. | P2 | A / S | Ingresos y neto del resumen |
| M030 | Guardar localmente varias vistas de analisis con periodo, cuenta y categoria, diferenciadas del filtro unico de movimientos. | P2 | A / M | Preferencias de graficas |

## 04. Busqueda y filtros de movimientos

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M031 | Seleccionar varias cuentas a la vez para analizar la economia familiar o una operacion entre bancos. | P1 | I / M | `movements-global`, lista `accountId` |
| M032 | Seleccionar varias categorias sin repetir consultas manualmente. | P1 | I / M | `movements-global`, lista `categoryId` |
| M033 | Filtrar por etiquetas existentes, con selector de catalogo. | P1 | I / M | `movements-global/tags`, filtro `tag` |
| M034 | Filtrar los movimientos de una propiedad desde Movimientos, no solo desde un agregado de alquileres. | P1 | I / M | `movements-global`, `propertyId` |
| M035 | Separar filtros de prestamo, financiacion, seguro, transferencia y devolucion en vez del unico filtro de vinculados. | P1 | I / M | `movements-global`, parametro `link` |
| M036 | Encontrar movimientos con documentos y movimientos sin justificante. | P1 | I / M | `link=documents` y `link=no_documents` |
| M037 | Ordenar por importe, cuenta o estado de revision, en ambas direcciones. | P1 | I / S | `sortBy`, `sortDir` |
| M038 | Guardar multiples filtros locales con nombre y eliminarlos individualmente; hoy se guarda un solo filtro. | P1 | A / M | `movementSavedFilter` |
| M039 | Consultar las vistas ya guardadas en la web para reutilizarlas en Android sin crear otras nuevas. | P2 | I / M | `GET movements-global/views` |
| M040 | Separar busqueda rapida en cache de busqueda completa en servidor, con resultados paginados y cobertura visible. | P1 | I / L | `globalSearchResults`, consultas por entidad |

## 05. Detalle y relaciones de movimientos

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M041 | Recuperar por ID un movimiento no descargado cuando se abre desde un enlace o un aviso. | P1 | I / M | `GET movements-global/:id` |
| M042 | Mostrar contexto remoto de la operacion, sin limitarse a nombres resueltos con cache local. | P1 | I / M | `GET movements-global/:id/context` |
| M043 | Consultar historial de cambios de un movimiento con fechas y campos modificados. | P2 | I / M | `GET movements-global/:id/changes` |
| M044 | Navegar desde la vinculacion al prestamo, seguro, financiacion o inmueble exacto, conservando el retorno al movimiento. | P1 | I / M | IDs de vinculacion y detalles de entidad |
| M045 | Mostrar ambos lados de una transferencia vinculada y explicar por que no es gasto de consumo. | P1 | I / M | Contexto de movimientos; enlaces de transferencia |
| M046 | Consultar gastos compartidos y saldos pendientes por persona sin registrar pagos desde Android. | P2 | I / M | `GET movements-global/owed` |
| M047 | Ver compra y devolucion relacionadas en un mismo detalle, con la parte aun no recuperada si el contrato la aporta. | P1 | I / M | `:id/context`, campos de refund |
| M048 | Mostrar liquidaciones de tarjeta como agrupacion de pagos, evitando interpretarlas como consumo adicional. | P1 | I / M | `GET movements-global/card-settlements` |
| M049 | Consultar candidatos de transferencia para entender que operaciones siguen sin conciliar, sin enlazarlas automaticamente. | P2 | I / M | `GET movements-global/transfers/suggestions` |
| M050 | Cargar el desglose completo desde el servidor al abrir un padre o hijo, aunque algunas partes queden fuera de las paginas actuales. | P1 | I / M | Detalle/contexto remoto; partes existentes en UI |

## 06. Cuentas y multimoneda

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M051 | Abrir todo el historico de una cuenta desde su detalle con filtro remoto, no solo los movimientos ya cargados. | P1 | I / M | `movements-global?accountId=...` |
| M052 | Mostrar evolucion individual del saldo seleccionando la serie de esa cuenta; indicar que el endpoint actual limita el conjunto a la moneda principal. | P1 | I / M | `accounts/balance-evolution`, `evolution.byAccount`; no admite filtro accountId |
| M053 | Mostrar por banco la evolucion conjunta de sus cuentas. | P2 | I / M | `banks/balance-evolution` |
| M054 | Clasificar cuentas corrientes, ahorro y tarjetas usando el catalogo real, para no presentar credito como efectivo. | P1 | I / M | `GET accounts`, DTO de cuenta |
| M055 | Mostrar posiciones separadas por moneda y un patrimonio consolidado convertido por el backend. | P1 | I / L | `fx/wealth` |
| M056 | Explicar tipo de cambio, fecha y procedencia manual o automatica de cada conversion. | P1 | I / M | `fx/wealth`, `parts` |
| M057 | Mostrar conversion no disponible en lugar de cero cuando falta un tipo de cambio. | P1 | I / S | Valores nulos de `fx/wealth` |
| M058 | Mostrar el historico de patrimonio convertido con el cambio correspondiente a cada mes. | P2 | I / M | `fx/wealth`, `history` |
| M059 | Consultar conciliaciones de saldo ya registradas y destacar las diferencias por cuenta y fecha. | P1 | I / M | `GET reports/balances` |
| M060 | Crear grupos locales de cuentas favoritas para cambiar de contexto rapido, sin alterar bancos ni cuentas en el servidor. | P2 | A / M | Preferencias locales + catalogo de cuentas |

## 07. Agenda de consulta

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M061 | Incorporar vista anual para localizar meses con mayor carga de vencimientos. | P1 | I / M | `GET calendar/year` |
| M062 | Incorporar vista semanal con lista de obligaciones, como alternativa al mes. | P2 | A / M | Eventos mensuales; cargar meses limítrofes |
| M063 | Filtrar eventos por seguro, prestamo, financiacion, renta, recurrente o manual. | P1 | A / S | `CalendarEvent.type` |
| M064 | Filtrar ingresos, gastos y eventos confirmados/no confirmados independientemente. | P1 | A / S | `direction`, `confirmed` |
| M065 | Buscar por concepto en varios meses, indicando el intervalo recorrido y sin fingir busqueda global ilimitada. | P2 | I / M | Consulta mensual/anual de calendario |
| M066 | Abrir la entidad de origen desde un evento: poliza, contrato, deuda o movimiento. | P1 | I / M | `sourceId`, tipo y detalle de entidad |
| M067 | Mostrar previsto, cobrado/pagado y pendiente cuando el backend aporta importes reales parciales. | P1 | I / M | DTO completo de evento, `actual` |
| M068 | Mostrar eventos atrasados con su fecha original y estado, en vez de tratarlos como proximos normales. | P1 | I / M | Evento `late`; `dashboard/overview.todo.overdue` |
| M069 | Guardar varios meses consultados para recuperar agenda reciente sin conexion; hoy hay un mes en el estado principal. | P2 | A / M | `SnapshotStore`, clave ano/mes |
| M070 | Fijar localmente eventos importantes y acceder a ellos aunque se cambie de mes. | P2 | A / S | Favoritos locales con ID y fecha de ocurrencia |

## 08. Prevision de tesoreria

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M071 | Mostrar saldo previsto a 30, 60 y 90 dias separado del historico real. | P1 | I / M | `dashboard/overview.forecast.at` |
| M072 | Advertir la primera fecha prevista de saldo negativo y los pagos que llevan a ella. | P1 | I / M | `forecast.firstNegative`, puntos y pendientes |
| M073 | Resaltar el saldo minimo previsto y el dia en que se produciria. | P1 | I / S | `forecast.lowest` |
| M074 | Mostrar riesgo por cuenta, aunque el total familiar siga positivo. | P1 | I / M | `forecast.alerts` |
| M075 | Separar en la prevision obligaciones conocidas y ritmo estimado de gasto variable. | P1 | I / M | `upcoming`, `forecast.dailyRhythm` |
| M076 | Consultar el gasto e ingreso esperados del proximo mes por categoria, con rango bajo/alto y metodo. | P2 | I / M | `insights/outlook` |
| M077 | Simular localmente una compra puntual contra la curva prevista sin guardar ni modificar movimientos. | P2 | A / M | Curva integrada por M071; escenario en memoria |
| M078 | Simular localmente el retraso de un ingreso esperado y ver si genera falta de liquidez. | P2 | A / M | Prevision y eventos integrados; no cambia agenda |
| M079 | Mostrar calidad de prevision segun meses disponibles y supuestos, con aviso cuando el historico es corto. | P1 | I / S | `outlook.monthsUsed`, `method` |
| M080 | Integrar festivos y dias habiles para estimar fechas bancarias efectivas, conservando siempre el vencimiento contractual. | P3 | B / L | Falta contrato/calendario laboral demostrado |

## 09. Avisos y notificaciones

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M081 | Crear bandeja de avisos del servidor, distinta del resumen local de atencion. | P1 | I / M | `GET notifications` |
| M082 | Mostrar contador remoto de no leidos en la navegacion y actualizarlo al volver a la app. | P2 | I / S | `notifications/unread-count` |
| M083 | Abrir desde cada aviso su movimiento, poliza o contrato con fallback si ya no existe. | P1 | I / M | Payload de notificacion; detalles por ID |
| M084 | Consultar el resumen financiero semanal dentro de Android. | P1 | I / M | `GET notifications/weekly` |
| M085 | Programar recordatorios locales de vencimientos con antelacion elegida por tipo de evento. | P1 | A / M | Agenda + planificador Android; permiso contextual |
| M086 | Configurar horas de silencio locales para evitar avisos financieros nocturnos. | P2 | A / S | Ajustes y planificacion local |
| M087 | Agrupar y deduplicar recordatorios locales por ocurrencia, manteniendo la fecha actualizada tras sincronizar. | P1 | A / M | Clave tipo/origen/fecha; estado local de avisos |
| M088 | Ofrecer nivel de contenido en pantalla bloqueada: generico, concepto o detalle, sin revelar importes con privacidad activa. | P1 | A / M | Canales y contenido de notificacion Android |
| M089 | Explicar si los recordatorios locales estan deshabilitados por permisos o por restricciones del dispositivo, con acceso a ajustes. | P2 | A / S | Estado de notificaciones Android |
| M090 | Incorporar entrega push nativa; no reutilizar como si fuera FCM el contrato actual de suscripcion Web Push. | P2 | B / XL | `notifications/push` actual es Web Push; falta puente nativo |

## 10. Presupuestos

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M091 | Crear pantalla de consulta de presupuestos activos con periodo y disponible. | P1 | I / L | `GET budgets` |
| M092 | Mostrar gasto real, limite y disponible por categoria del presupuesto. | P1 | I / M | `GET budgets/:id` |
| M093 | Avisar localmente cuando una categoria alcanza un umbral configurable del presupuesto. | P1 | A / M | Datos integrados por M092; umbral local |
| M094 | Comparar porcentaje consumido con tiempo transcurrido para detectar un ritmo excesivo. | P1 | A / S | Periodo y categorias de presupuesto |
| M095 | Abrir movimientos que explican el consumo de una categoria presupuestaria. | P1 | I / M | Presupuesto + `movements-global` |
| M096 | Consultar historico de presupuestos y sus cierres sin alterar el presupuesto activo. | P2 | I / M | `GET budgets/history` |
| M097 | Comparar dos presupuestos ya existentes desde Android. | P2 | I / M | `POST budgets/compare`, calculo |
| M098 | Consultar un borrador de propuesta basado en historico sin guardarlo ni activarlo. | P2 | I / M | `POST budgets/proposal`; comprobar efectos antes de integrar |
| M099 | Mostrar categorias sin asignacion presupuestaria que ya estan generando gasto. | P1 | I / M | Presupuesto + agregacion por categoria |
| M100 | Proyectar fin de periodo al ritmo actual y mostrar el supuesto, sin presentarlo como gasto confirmado. | P2 | A / M | Consumo y fechas del presupuesto |

## 11. Ahorro y reservas

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M101 | Consultar objetivos de ahorro con avance, importe pendiente y fecha objetivo. | P1 | I / L | `GET savings/goals` |
| M102 | Mostrar el ritmo mensual necesario para llegar a cada objetivo segun el calculo del backend. | P1 | I / S | Progreso y `monthlyPace` de objetivos |
| M103 | Consultar aportaciones y su procedencia sin anadir aportaciones nuevas desde el movil. | P2 | I / M | DTO de `savings/goals` |
| M104 | Destacar objetivos retrasados y explicar la diferencia entre ahorro registrado y objetivo. | P1 | I / S | Progreso de objetivo |
| M105 | Consultar fondo de emergencia en meses cubiertos y dinero pendiente. | P1 | I / M | `GET savings/emergency` |
| M106 | Explicar que cuentas y gastos fijos se usan para calcular el fondo de emergencia. | P1 | I / S | `emergency.accounts`, `fixedCategories`, `basis` |
| M107 | Consultar gastos anuales previstos y la reserva mensual necesaria para cada uno. | P1 | I / M | `GET savings/annual` |
| M108 | Mostrar sugerencias de gastos anuales detectados para descubrir obligaciones olvidadas, sin aceptarlas automaticamente. | P2 | I / M | Respuesta de `savings/annual`; validar sugerencias |
| M109 | Simular localmente como cambia la fecha de un objetivo con una aportacion mensual distinta. | P2 | A / M | Objetivo integrado; escenarios locales |
| M110 | Ofrecer widget especifico de objetivo o fondo de emergencia, independiente del widget de resumen existente. | P2 | A / M | Cache de ahorro integrada por M101/M105 |

## 12. Suscripciones e interpretacion del gasto

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M111 | Consultar suscripciones detectadas con frecuencia, coste mensual equivalente y coste anual. | P1 | I / M | `GET insights/watch` |
| M112 | Revisar aumentos de precio o cobros inusuales detectados por las senales del backend. | P1 | I / M | `insights/watch`, `signals` |
| M113 | Mostrar cargos posteriores a una baja registrada como alerta a revisar, sin dar por probado un cobro indebido. | P1 | I / M | Senales y `cancelledSince` de suscripciones |
| M114 | Simular ahorro anual seleccionando suscripciones a prescindir, solo en memoria y sin marcarlas como canceladas. | P2 | A / M | Costes integrados por M111 |
| M115 | Consultar indice de salud financiera con desglose de factores y limitaciones, no solo una puntuacion opaca. | P2 | I / M | `GET insights/health-score` |
| M116 | Preguntar en lenguaje natural por gastos/ingresos y mostrar los filtros interpretados junto a la respuesta. | P2 | I / L | `POST insights/ask` |
| M117 | Convertir una respuesta de consulta en acceso a los movimientos que la justifican, verificando el filtro interpretado. | P2 | I / M | Respuesta de `insights/ask` + movimientos |
| M118 | Consultar las ideas de ahorro ya guardadas por el servidor, indicando fecha y base de calculo. | P2 | I / M | `GET insights/ideas` |
| M119 | Mostrar que datos utiliza la IA, proveedor activo y consumo antes de activar funciones que puedan enviarlos. | P1 | I / M | `settings/ai/privacy`, `usage`, configuracion visible |
| M120 | Ofrecer analisis determinista de gasto por comercio con agregaciones, sin necesitar proveedor de IA. | P1 | I / M | `movements-global/summary?by=merchant` |

## 13. Deuda: informacion completa

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M121 | Consultar el cuadro completo de cuotas de cada prestamo o financiacion, no solo el proximo pago. | P1 | I / L | `loans/:id/payment-schedule`, `financings/:id/payment-schedule` |
| M122 | Desglosar cada cuota en capital, intereses y saldo posterior, respetando lo informado por el cuadro. | P1 | I / M | Respuestas de payment-schedule |
| M123 | Consultar movimientos ya vinculados a una deuda para comprobar pagos reales frente a cuotas previstas. | P1 | I / M | `loans/:id/linked-movements`, equivalente financing |
| M124 | Mostrar cuotas de financiacion pendientes o atrasadas en una vista especifica del contrato. | P1 | I / M | `financings/:id/pending-installments` |
| M125 | Consultar ratio de endeudamiento con ingresos y carga usados en el calculo. | P1 | I / M | `loans/debt-ratio` |
| M126 | Mostrar coste total del prestamo, incluyendo el desglose de costes que calcule el backend. | P1 | I / M | `loans/:id/cost` |
| M127 | Consultar proxima revision de tipo y su base de calculo en prestamos variables. | P1 | I / M | `loans/:id/rate-review` |
| M128 | Consultar las referencias Euribor disponibles con su fecha, sin tratarlas como una cotizacion en tiempo real. | P2 | I / M | `loans/euribor` |
| M129 | Consultar financiaciones archivadas en una vista historica, separada de deuda activa y excluida de sus totales. | P2 | I / M | `GET financings`; validar filtro/estado del listado |
| M130 | Mostrar fecha estimada de quedar libre de deuda y evolucion individual por financiacion. | P2 | I / M | `dashboard/overview.debtsEnd`, `financings/:id/evolution` |

## 14. Simuladores de deuda

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M131 | Simular amortizacion extraordinaria puntual y mostrar ahorro de intereses y nueva fecha estimada sin registrar pagos. | P1 | I / L | `POST loans/:id/simulate/extra`, `amount` |
| M132 | Simular una aportacion extra mensual recurrente para comparar esfuerzo sostenido frente a una aportacion unica. | P2 | I / M | Mismo calculo, parametro `monthly` |
| M133 | Incluir la comision de amortizacion en el balance de ahorro para evitar comparar solo intereses. | P1 | I / S | Parametro `feePercent` del simulador |
| M134 | Simular varios cambios de tipo de interes y mostrar la sensibilidad de las cuotas. | P1 | I / M | `POST loans/:id/simulate/rates`, `deltas` |
| M135 | Comparar una oferta de refinanciacion incluyendo gastos iniciales y productos/costes mensuales. | P2 | I / L | `POST loans/:id/simulate/offer` |
| M136 | Consultar un plan global de amortizacion con una cantidad extra disponible y comparar prioridades de deuda. | P2 | I / M | `GET loans/debt-plan?extra=...` |
| M137 | Guardar escenarios localmente con nombre, fecha y parametros, sin convertirlos en contratos ni movimientos. | P2 | A / M | Resultados integrados de simulacion |
| M138 | Comparar en tabla dos escenarios locales conservando capital, tipos y fecha de referencia. | P2 | A / M | Escenarios de M137 |
| M139 | Descargar el cuadro de amortizacion en PDF o XLSX mediante el generador del backend. | P2 | I / M | `loans/:id/schedule/export?format=...` |
| M140 | Advertir que un escenario ha quedado obsoleto tras una cuota, revision de tipo o cambio de contrato. | P1 | A / M | Huella/fecha de datos base guardados con escenario |

## 15. Inmuebles y rentabilidad

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M141 | Comparar inmuebles con las mismas metricas y periodo, diferenciando margen de explotacion de ROI. | P1 | I / L | `properties/compare`, `properties/:id/roi` |
| M142 | Comparar resultados de alquileres entre ejercicios sin cambiar de ano y recordar cifras manualmente. | P1 | I / M | `rentals/year-comparison` |
| M143 | Consultar estacionalidad de ingresos/gastos para anticipar meses habitualmente deficitarios. | P2 | I / M | `rentals/seasonal-analysis` |
| M144 | Mostrar ranking completo de propiedades, con orden por la metrica soportada y sin limite visual fijo de doce. | P2 | I / M | `rentals/top-properties`; listado actual `take(12)` |
| M145 | Consultar los movimientos y categorias de un mes concreto de un inmueble. | P1 | I / M | `properties/:id/month-details` |
| M146 | Mostrar evolucion de gastos por categoria dentro de una propiedad para localizar mantenimiento creciente. | P2 | I / M | `properties/:id/category-evolution` |
| M147 | Consultar el informe fiscal de inmuebles con conceptos y ejercicio, dejando claro que es un informe de datos, no asesoramiento fiscal. | P2 | I / L | `properties/tax` |
| M148 | Exportar el informe fiscal generado por el servidor para su revision externa. | P2 | I / M | `properties/tax/export` |
| M149 | Consultar incidencias de un inmueble con estado e historial disponible, sin permitir cambios inicialmente. | P2 | I / M | `properties/:id/incidents` |
| M150 | Consultar lecturas de suministros y su evolucion por inmueble para detectar consumos inusuales. | P2 | I / M | `properties/:id/readings` |

## 16. Contratos y cobro de alquileres

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M151 | Crear vista de contratos por inmueble con inquilino, vigencia y renta contractual. | P1 | I / L | `rental-contracts`, `property/:propertyId` |
| M152 | Consultar el libro de rentas para distinguir devengado, cobrado y pendiente. | P1 | I / M | `GET rental-contracts/ledger` |
| M153 | Mostrar cobros parciales y su saldo pendiente en la ficha del contrato. | P1 | I / M | Contrato y ledger; conciliar con eventos `actual` |
| M154 | Consultar recibos ya emitidos con periodo, estado y contrato. | P2 | I / M | `GET rental-contracts/receipts` |
| M155 | Descargar el PDF de un recibo existente sin emitir ni enviar uno nuevo. | P2 | I / S | `rental-contracts/receipts/:receiptId/pdf` |
| M156 | Consultar propuesta y fecha de revision de renta, mostrando formula y referencia disponibles. | P1 | I / M | `rental-contracts/:id/rent-review` |
| M157 | Mostrar historial de cambios de renta si el detalle del contrato lo aporta, separado de cobros bancarios. | P2 | I / M | `GET rental-contracts/:id`; ampliar DTO |
| M158 | Identificar periodos sin contrato activo entre vigencias para explicar meses sin renta prevista. | P2 | I / M | Contratos por propiedad; calculo de intervalos |
| M159 | Filtrar el libro de rentas por inquilino, propiedad y situacion de cobro mediante los datos y filtros admitidos. | P1 | I / M | Ledger y catalogo de contratos |
| M160 | Abrir desde un cobro del contrato su movimiento real, y desde el movimiento volver al contrato. | P1 | I / M | Referencias de ledger + detalle de movimiento |

## 17. Seguros: mas alla del vencimiento

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M161 | Consultar composicion de la cartera por tipo o compania, distinta de la comparacion de coberturas existente. | P2 | I / M | `GET insurances/composition` |
| M162 | Mostrar evolucion de primas y coste a lo largo del tiempo. | P1 | I / M | `GET insurances/evolution` |
| M163 | Consultar posibles solapamientos de coberturas como casos a revisar, no como duplicidades confirmadas. | P1 | I / M | `GET insurances/overlaps` |
| M164 | Consultar condiciones de renovacion y ofertas guardadas de una poliza. | P1 | I / M | `GET insurances/:id/renewal` |
| M165 | Comparar oferta guardada con coste vigente, mostrando diferencias y datos ausentes. | P2 | I / M | Detalle de renovacion y prima actual |
| M166 | Consultar siniestros de una poliza con estado y fechas. | P2 | I / M | `GET insurances/:id/claims` |
| M167 | Leer notas de seguimiento de un siniestro y abrir su documentacion relacionada cuando exista vinculacion. | P2 | I / M | Claims + documentos por entidad soportada |
| M168 | Consultar los seguros asociados a un inmueble o deuda desde esa entidad. | P1 | I / M | `insurances/related` |
| M169 | Abrir los recibos bancarios vinculados a una poliza para comprobar lo realmente pagado. | P1 | I / M | `movements/by-insurance`, validar query |
| M170 | Incorporar una fecha especifica de preaviso de no renovacion, distinta del vencimiento, con recordatorio configurable. | P2 | B / M | No asumir plazo contractual a partir de endDate |

## 18. Documentos y justificantes

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M171 | Crear biblioteca de documentos con filtros de los metadatos admitidos por el servidor. | P1 | I / L | `GET documents` |
| M172 | Consultar justificantes desde la ficha de su movimiento, poliza, propiedad o contrato cuando la entidad este soportada. | P1 | I / M | `documents/entity/:entityType/:entityId` |
| M173 | Abrir o descargar un documento mediante acceso autenticado, sin exponer tokens en enlaces compartidos. | P1 | I / M | `documents/:id`, `:id/download` |
| M174 | Consultar facturas o justificantes que faltan para un ejercicio. | P1 | I / M | `GET documents/missing?year=...` |
| M175 | Mostrar contador de documentos por contexto para descubrir adjuntos sin entrar en cada ficha. | P2 | I / M | `GET documents/counts`; validar desglose |
| M176 | Leer datos extraidos del documento y su estado de lectura, diferenciando extraccion de dato confirmado. | P2 | I / M | `GET documents/:id` |
| M177 | Consultar sugerencias de vinculacion documental con su entidad candidata sin aplicarlas automaticamente. | P2 | I / M | `GET reports/document-suggestions` |
| M178 | Descargar un archivo de documentos filtrado para revision externa, avisando de su contenido sensible. | P2 | I / M | `GET documents/archive` |
| M179 | Guardar documentos seleccionados para consulta offline con caducidad y borrado local explicitos. | P2 | A / L | Descarga autenticada + cache privada local |
| M180 | Previsualizar datos de un ticket fotografiado antes de guardarlo o crear movimientos, usando la nueva lectura del backend y avisando de la subida de la imagen. | P3 | I / M | `POST documents/read-ticket`; comprobar politica de lectura y retencion |

## 19. Informes y cierre de periodos

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M181 | Consultar informe anual con ingresos, gastos y los desgloses que devuelve el backend. | P1 | I / L | `GET reports/year/:year` |
| M182 | Consultar meses cerrados, fechas y notas, sin cerrar ni reabrir desde Android. | P1 | I / M | `GET reports/closings` |
| M183 | Abrir revision previa al cierre de un mes para ver que informacion esta pendiente. | P1 | I / M | `GET reports/closings/:month` |
| M184 | Consultar catalogo de informes personalizados ya guardados en la web. | P2 | I / M | `GET reports/custom` |
| M185 | Ejecutar un informe personalizado con filtros admitidos sin guardar cambios en su definicion. | P2 | I / M | `POST reports/custom/run` |
| M186 | Generar y descargar PDF mensual, anual o personalizado desde el servidor. | P1 | I / M | `POST reports/pdf` |
| M187 | Exportar todos los resultados de una busqueda desde servidor, no solo el subconjunto cargado en Android. | P1 | I / M | `GET movements-global/export` |
| M188 | Elegir columnas y formato CSV/XLSX de la exportacion, en vez del CSV local fijo actual. | P2 | I / M | Parametros `columns`, `format` del export |
| M189 | Mostrar sugerencias de vinculacion financiera pendientes como una lista de revision de solo lectura. | P2 | I / M | `GET reports/linking-suggestions` |
| M190 | Comparar varios ejercicios completos con las mismas metricas y advertir anos incompletos. | P2 | I / M | Varias consultas `reports/year/:year` |

## 20. Calidad de datos y operacion

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M191 | Consultar historial de importaciones y sus lotes para saber cuando llegaron los ultimos datos. | P1 | I / M | `GET imports`, `imports/history` |
| M192 | Revisar preview de un lote ya subido con sus incidencias antes de decidir en la web si se aplica. | P2 | I / M | `GET imports/:id/preview` |
| M193 | Consultar diagnostico de integridad con entidades afectadas y explicacion de cada incidencia. | P1 | I / M | `GET integrity` |
| M194 | Consultar auditoria de reglas de categorizacion para entender categorias automaticas inesperadas. | P2 | I / M | `GET category-rules/audit` |
| M195 | Consultar movimientos similares a uno seleccionado como ayuda para revisar su coherencia. | P2 | I / M | `GET category-rules/similar/:movementId` |
| M196 | Consultar reglas de automatizacion y sus ejecuciones para saber por que un dato ha cambiado. | P2 | I / M | `GET automations`, `:id/logs` |
| M197 | Ofrecer a administradores el historial de ejecuciones de tareas programadas, sin ejecutar tareas desde el movil. | P3 | I / M | `scheduled-jobs/:id/executions`, `config/audit/:jobName` |
| M198 | Mostrar a administradores estado y antiguedad de la ultima copia de seguridad, sin incluir restauracion. | P2 | I / M | `GET admin/backup/status`; respetar auth propia |
| M199 | Construir navegacion segun permisos reales y ocultar modulos administrativos no autorizados, sin confiar solo en ocultacion visual. | P1 | I / M | `GET auth/permissions`; autorizacion sigue en servidor |
| M200 | Negociar capacidades/version de API y mostrar funciones no compatibles antes de intentar cargarlas. | P1 | B / L | Nuevo contrato de capabilities; health por si solo no basta |

## 21. Experiencia Android, acceso y privacidad

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M201 | Acceso con passkeys nativas mediante Credential Manager, validando RP ID, dominio y asociacion de la app. | P2 | B / XL | Auth passkeys existe para web; compatibilidad nativa no demostrada |
| M202 | Consultar estado de doble factor y credenciales registradas en una pantalla de seguridad de solo lectura. | P1 | I / M | `auth/2fa/status`, `GET auth/passkeys` |
| M203 | Consultar dispositivos y actividad de sesiones para reconocer accesos propios y saber cuales siguen activos. | P1 | I / M | `auth/session/activity`, `session/last-activity` |
| M204 | Permitir codigo de recuperacion de 2FA en un flujo separado, sin limitarlo al campo actual de seis digitos; validar su formato con backend. | P1 | I / M | `auth/2fa/verify`; UI actual filtra digitos |
| M205 | Configurar bloqueo automatico tras inactividad o al volver del segundo plano, conservando el desbloqueo biometrico existente. | P1 | A / M | Ciclo de vida y `BiometricGate` |
| M206 | Revelar un solo importe temporalmente tras autenticacion local, sin desactivar toda la privacidad de la app. | P2 | A / M | Politica local de privacidad y biometria |
| M207 | Ofrecer un nivel adicional que oculte conceptos, nombres de cuentas e inquilinos, no solo importes. | P1 | A / M | Politica de privacidad aplicada a texto libre y busqueda |
| M208 | Pedir confirmacion explicita del nivel de datos al exportar/compartir con privacidad activa, incluyendo opcion de exportacion anonimizada. | P1 | A / M | `exportMovementsCsv`, compartir y descargas futuras |
| M209 | Restaurar filtros, seleccion y posicion de lectura tras rotacion o recreacion del proceso sin volver a una consulta distinta. | P1 | A / L | Estado de navegacion/Compose; persistencia acotada por usuario |
| M210 | Incorporar modo demostracion totalmente local con datos ficticios para ensenar la app sin iniciar sesion ni modificar el servidor. | P3 | A / L | Fixture local separado de sesion/cache reales |

## 22. Ampliaciones opcionales de edicion

Estas diez propuestas NO forman parte de la recomendacion inicial de cliente de consulta. Cada una requiere aprobacion de alcance, permisos, confirmaciones, tratamiento de conflictos y criterios de recuperacion ante errores. No basta con que el endpoint exista.

| ID | Mejora y beneficio | Prioridad | Via / talla | Base |
| --- | --- | --- | --- | --- |
| M211 | Revisar y corregir categoria, notas, etiquetas o estado de un movimiento desde su detalle. | P2 | O / L | `PATCH movements-global/:id` |
| M212 | Marcar revisados o asignar categoria a una seleccion de movimientos, mostrando antes numero y contexto de afectados. | P2 | O / L | `mark-reviewed`, `assign-category` globales |
| M213 | Confirmar/desconfirmar una ocurrencia de agenda, diferenciando confirmacion manual de un pago bancario registrado. | P2 | O / M | `POST/DELETE calendar/confirm` |
| M214 | Gestionar eventos manuales y reprogramar ocurrencias sin alterar su origen contractual. | P2 | O / L | `calendar/manual`, `calendar/override`, alias |
| M215 | Crear, ajustar y activar un presupuesto desde Android con revision previa del resultado. | P3 | O / L | CRUD y activate de budgets |
| M216 | Gestionar objetivos y registrar aportaciones de ahorro, explicando si son registros contables o transferencias reales. | P3 | O / L | Goals y contributions de savings |
| M217 | Adjuntar un justificante desde camara o archivos y vincularlo a una entidad, con revision antes de subir. | P2 | O / L | `POST documents`, `PATCH documents/:id` |
| M218 | Registrar ofertas de renovacion y seguimiento de siniestros desde la ficha de seguro, sin cancelaciones automaticas. | P3 | O / L | Offer y claims de insurances |
| M219 | Registrar liquidaciones de rentas y emitir recibos previa comprobacion, sin confundirlas con la recepcion bancaria efectiva. | P3 | O / L | Settlements y receipts de rental-contracts |
| M220 | Subir y aplicar una importacion bancaria con preview obligatorio, comprobacion de duplicados y confirmacion del lote exacto. | P3 | O / XL | `POST imports`, `:id/preview`, `:id/apply` |

## Propuesta de priorizacion

### Primera tanda: confianza y consulta util

Atender primero M001 y M004. Confirmar con datos de prueba M003, M005-M010 y completar la compatibilidad de seguros M002. No necesitan un rediseno total ni ampliar el producto a escritura financiera.

Las primeras quince elegidas por relacion valor/dependencia son: **M001, M004, M005, M006, M007, M008, M010, M011, M014, M021, M041, M051, M067, M187 y M208**. No implican que las quince sean de esfuerzo pequeno: las que cambian estado compartido o divisas requieren mas cuidado.

### Segunda tanda: reducir consultas a la web

Tres modulos de alto retorno: **Presupuestos** (M091-M100), **Ahorro** (M101-M110) y **Avisos/documentos** (M081-M089, M171-M179). Elegir primero los que se usan realmente en la web; no implementarlos todos a la vez.

### Tercera tanda: analisis especializado

Deuda completa y simulaciones (M121-M140), contratos y cobros (M151-M160), renovaciones y siniestros (M161-M169). Primero consulta; despues decidir si alguna operacion del bloque 22 merece entrar en el movil.

### No empezaria por aqui

- Un chatbot generico usando MCP: no sustituye a los contratos de `insights/ask` ni a una UI financiera verificable.
- Restauracion de copias desde el movil, purgas o borrados masivos.
- Push nativo sin resolver previamente permisos, privacidad y compatibilidad del contrato actual.
- Crear o editar todo lo que permite la web: contradice el alcance actual y multiplica riesgos de uso.
- Cambios cosmeticos como prioridad frente a cifras correctas, cobertura completa y acceso al origen del dato.

## Dependencias para no duplicar trabajo

- Base comun: M005/M006/M041 antes de enlaces a listas y detalles remotos completos.
- Contextos y divisas: M007/M008 antes de comparar graficas, cuentas y totales de modulos nuevos.
- Entidades: M151 antes de muchas vistas de cobro; M171/M173 antes de documentos offline o adjuntos.
- Previsiones: M071 y DTO completos antes de escenarios locales M077/M078; escenario no modifica fecha ni importe real.
- Presupuestos/ahorro/avisos: cada bloque comparte su carga, modelos y cache; no estimar cada fila como una implementacion independiente desde cero.
- Privacidad: M207/M208 y el modo global existente deben aplicarse tambien a nuevas pantallas, archivos, avisos, accesibilidad y widgets.
- Compatibilidad y permisos: M199/M200 son transversales; una funcion no disponible se marca como tal, nunca como importe cero.

## Criterios de validacion comunes

1. Las cifras de Android coinciden con respuestas del backend para el mismo usuario, moneda, filtros y fechas.
2. Transferencias, padres de desgloses y devoluciones siguen las reglas del backend: no se vuelven a definir por el signo del importe.
3. Las listas indican si estan completas; los totales financieros no se calculan sobre una muestra sin avisar.
4. Se distinguen historico, previsto, simulado, parcial, desconocido y dato no disponible.
5. Se prueban cero resultados, error parcial, sin conexion, sesion caducada y respuesta antigua tras cambiar filtros.
6. La privacidad cubre texto libre, semantica de accesibilidad, notificaciones, exportaciones, widgets y capturas segun la politica elegida.
7. Fechas de cierre, fin de mes, cambio de ano, zonas horarias e importes negativos tienen casos explicitos.
8. Las escrituras del bloque opcional tienen autorizacion real, vista previa y manejo de reintentos/conflictos; no solo un boton oculto.

## Fuentes y reproduccion

- [Rutas individuales y lineas](inventario-api.csv). Este archivo conserva los registros extraidos; handlers largos se abrevian a 180 caracteres y no sustituyen su lectura.
- [Generador AST del inventario](inventariar-api.cjs). Usa TypeScript ya instalado en el backend; no instala dependencias ni llama al servidor.
- [Version de Android](../app/build.gradle.kts).
- [Repositorio de red](../app/src/main/java/com/contaapp/android/data/ContaRepository.kt) y [limites de paginacion](../app/src/main/java/com/contaapp/android/core/AppConfig.kt).
- [Estado, carga, cache y exportacion](../app/src/main/java/com/contaapp/android/MainViewModel.kt).
- [Pantallas actuales](../app/src/main/java/com/contaapp/android/ui/screens/).
- [Privacidad nativa y biometria](../app/src/main/java/com/contaapp/android/MainActivity.kt).
- [Montaje de API](../../contmovapp/backend/src/routes/index.ts) y [montaje en servidor](../../contmovapp/backend/src/server.ts).
- [Filtros de movimientos](../../contmovapp/backend/src/features/movements/validators/movement-tools.validator.ts).
- [Filtros del dashboard](../../contmovapp/backend/src/features/dashboard/dashboard.validator.ts) y [overview actual](../../contmovapp/backend/src/features/dashboard/overview.service.ts).
- [Analisis de deuda](../../contmovapp/backend/src/features/loans/controllers/loan-analysis.controller.ts) y [parametros de simulacion](../../contmovapp/backend/src/features/loans/validators/loan-analysis.validator.ts).
- [Ahorro](../../contmovapp/backend/src/features/savings/savings.service.ts), [conversiones](../../contmovapp/backend/src/features/fx/fx.service.ts) e [insights](../../contmovapp/backend/src/features/insights/insights.service.ts).

Desde la raiz de ContaApp:

```powershell
node docs/inventariar-api.cjs C:/Codigo/contmovapp/backend
$api = Import-Csv docs/inventario-api.csv
$api.Count
$api | Group-Object method | Select-Object Name,Count
```

El inventario es una fotografia de los ficheros locales revisados. Ejecutarlo tras futuros cambios actualizara los recuentos, no demuestra que esa misma version este desplegada.
