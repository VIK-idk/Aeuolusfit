# AeolusFit · Firestore

La plantilla de reglas sustituye el UID privado del titular por `__M001_UID__`. En producción se usa el UID de la cuenta vinculada. No desplegar la plantilla directamente. Las pruebas utilizan ese marcador como identificador de un usuario ficticio.

## Datos

| Ruta | Uso |
| --- | --- |
| usuarios/{uid} | Cuenta, edad, localidad, foto reducida y preferencias de bienvenida |
| usuarios/{uid}/configuracion/perfiles | Mapa de perfiles térmicos, ajuste en grados y orden por identificador |
| usuarios/{uid}/configuracion/estado_actual | Identificador activo compartido con el gateway |
| usuarios/{uid}/configuracion/iot | Estado de vinculación. No otorga permisos sobre los sensores |
| usuarios/{uid}/familiares/{perfil} | Recomendación y lista historialMemoriaIA |
| usuarios/{uid}/familiares/{perfil}/mensajesChat/{id} | Mensajes ordenados por timestamp |
| usuarios/{uid}/moviles/{id} | Token de notificaciones y seis preferencias por instalación |
| usuarios/{uid}/avisosSistema/{tipo} | Registro diario gestionado por el backend |
| prendas/{id} | Consulta por uidUsuario y, opcionalmente, categoría. Foto en miniatura |
| dispositivos_iot/M001 | Clima y puerta con marcas independientes en milisegundos UTC |

El propietario de la cuenta puede consultar su catálogo y editar sus propios datos. El gateway con Firebase Admin escribe las lecturas. El acceso a M001 está limitado a la cuenta vinculada. No se asigna a otras cuentas con solo introducir el código.

## Pruebas locales

Con Node, Java y la CLI de Firebase instalados, desde esta carpeta ejecuta `npm install` y `npm test`. Usa un proyecto demo sin datos reales y el emulador de Firestore en el puerto 8080. No despliega reglas.
