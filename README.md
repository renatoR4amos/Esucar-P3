# ESUCAR - Aula Virtual Móvil

Aplicación móvil institucional desarrollada en **Kotlin**, **Jetpack Compose**, **Room (SQLite)** y **Supabase** para la Escuela de Suboficiales de Carabineros de Chile (ESUCAR). Centraliza el acceso a asignaturas por semestre, seguimiento del avance académico, mensajería docente-estudiante y lectura de materiales sin conexión.

---

## Arquitectura

Patrón **MVVM (Model - View - ViewModel)** con almacenamiento híbrido (online en Supabase + caché y biblioteca física offline en Room y almacenamiento interno):

```text
app/src/main/java/com/example/repositorioesucar/
├── data/
│   ├── local/         # Room SQLite (AppDatabase, DAOs, SessionManager, OfflineFileManager)
│   └── remote/        # SupabaseClient (API REST + Storage + SHA-256)
├── model/             # Malla curricular de 24 asignaturas, materiales y estado académico
├── navigation/        # NavHost con control de sesión y rutas separadas por rol
├── ui/
│   ├── components/    # Barra de progreso, visor PDF offline, notificaciones, badges y perfil
│   ├── screens/       # Portal Estudiante, Portal Docente, Acceso y Gestión de Alumnos
│   └── theme/         # Paleta institucional ESUCAR (Material 3)
└── viewmodel/         # Estado reactivo con StateFlow (Auth, Progreso, Consultas)
```

---

## Funcionalidades Principales

### Acceso y Navegación Segura
* Autenticación institucional contra Supabase con contraseñas cifradas en SHA-256 y respaldo local en Room para modo sin conexión.
* Separación estricta de vistas por perfil (`ESTUDIANTE` y `DOCENTE`) con persistencia de sesión y limpieza de historial al cerrar sesión.
* Registro de alumnos con semestre asignado y registro de nuevos docentes administrado desde el Portal Docente.

### Portal del Estudiante
* **Mis Cursos:** Muestra únicamente las asignaturas del semestre en curso (más asignaturas pendientes de semestres anteriores, si corresponde) y una vista separada de asignaturas aprobadas.
* **Progreso Académico:** Seguimiento en tiempo real del avance por asignatura, avance del semestre en curso y avance general de la carrera.
* **Consultas:** Envío de dudas académicas por asignatura y visualización directa de la respuesta del docente.
* **Modo Offline:** Descarga física de documentos PDF/imágenes al almacenamiento interno del dispositivo con visor integrado operable sin conexión a internet.

### Portal del Docente
* **Cátedras:** Selección de asignatura y unidad temática para publicar nuevos materiales (apuntes o archivos PDF/imágenes en Supabase Storage).
* **Bandeja de Consultas:** Filtrado por estado (`Pendientes` / `Respondidas`) y respuesta directa a los alumnos.
* **Gestión de Usuarios:** Nómina institucional y creación de perfiles de estudiantes (asignando semestre y ramo pendiente opcional) y docentes.

---

## Configuración Inicial de Base de Datos (Supabase)

1. Abrir el **SQL Editor** del proyecto en Supabase.
2. Ejecutar el contenido de `supabase_setup.sql` para crear las 4 tablas (`usuarios`, `materiales`, `progreso`, `mensajes`), el bucket público `materiales` y los perfiles iniciales.

## Compilación y Ejecución

1. Abrir la carpeta raíz del proyecto en Android Studio.
2. Sincronizar Gradle y ejecutar en un dispositivo o emulador Android (API 24+).
