-- ============================================================
-- ESUCAR AULA VIRTUAL - BASE DE DATOS SUPABASE (4 TABLAS)
-- Pegar en Supabase -> SQL Editor -> New Query -> Run
-- ============================================================

-- 1. Usuarios (Docentes y Estudiantes con semestre asignado)
CREATE TABLE IF NOT EXISTS public.usuarios (
    id BIGSERIAL PRIMARY KEY,
    nombre TEXT NOT NULL,
    correo TEXT UNIQUE NOT NULL,
    clave TEXT NOT NULL,
    rol TEXT NOT NULL CHECK (rol IN ('ESTUDIANTE', 'DOCENTE')),
    semestre_actual INT NOT NULL DEFAULT 1,
    ramos_pendientes TEXT NOT NULL DEFAULT ''
);

-- 2. Materiales cargados por docentes a una unidad
CREATE TABLE IF NOT EXISTS public.materiales (
    id BIGSERIAL PRIMARY KEY,
    asignatura_id INT NOT NULL,
    unidad_numero INT NOT NULL,
    titulo TEXT NOT NULL,
    tipo TEXT NOT NULL,
    contenido TEXT NOT NULL,
    docente_nombre TEXT NOT NULL,
    fecha TEXT NOT NULL DEFAULT ''
);

-- 3. Progreso de estudio por estudiante y material
CREATE TABLE IF NOT EXISTS public.progreso (
    id BIGSERIAL PRIMARY KEY,
    correo_alumno TEXT NOT NULL,
    material_id TEXT NOT NULL,
    asignatura_id INT NOT NULL,
    UNIQUE (correo_alumno, material_id)
);

-- 4. Mensajes / Consultas entre estudiante y docente
CREATE TABLE IF NOT EXISTS public.mensajes (
    id BIGSERIAL PRIMARY KEY,
    correo_alumno TEXT NOT NULL,
    nombre_alumno TEXT NOT NULL,
    asignatura_nombre TEXT NOT NULL,
    asunto TEXT NOT NULL,
    mensaje TEXT NOT NULL,
    respuesta TEXT NOT NULL DEFAULT '',
    estado TEXT NOT NULL DEFAULT 'PENDIENTE',
    fecha TEXT NOT NULL
);

-- Acceso directo desde la app movil mediante API Key
ALTER TABLE public.usuarios DISABLE ROW LEVEL SECURITY;
ALTER TABLE public.materiales DISABLE ROW LEVEL SECURITY;
ALTER TABLE public.progreso DISABLE ROW LEVEL SECURITY;
ALTER TABLE public.mensajes DISABLE ROW LEVEL SECURITY;

GRANT USAGE ON SCHEMA public TO anon, authenticated;
GRANT ALL ON TABLE public.usuarios, public.materiales, public.progreso, public.mensajes TO anon, authenticated;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO anon, authenticated;

-- Bucket publico para archivos adjuntos (PDF / Imagenes)
INSERT INTO storage.buckets (id, name, public)
VALUES ('materiales', 'materiales', true)
ON CONFLICT (id) DO NOTHING;

DROP POLICY IF EXISTS "materiales_all" ON storage.objects;
CREATE POLICY "materiales_all" ON storage.objects
    FOR ALL TO anon, authenticated
    USING (bucket_id = 'materiales')
    WITH CHECK (bucket_id = 'materiales');

-- ============================================================
-- CUENTAS INICIALES (3 ESTUDIANTES + 2 DOCENTES)
-- Clave estudiantes: esucar123 | Clave docentes: docente123
-- ============================================================
INSERT INTO public.usuarios (nombre, correo, clave, rol, semestre_actual, ramos_pendientes) VALUES
('Cabo Matías Rojas',      'm.rojas@esucar.cl',   'a8d7bdef9a1a80b5a3be7893d5ca60c8819128eb9db4b83d1df70ff4666e5bc9', 'ESTUDIANTE', 1, ''),
('Cabo Camila Soto',       'c.soto@esucar.cl',    'a8d7bdef9a1a80b5a3be7893d5ca60c8819128eb9db4b83d1df70ff4666e5bc9', 'ESTUDIANTE', 2, ''),
('Sargento Diego Morales', 'd.morales@esucar.cl', 'a8d7bdef9a1a80b5a3be7893d5ca60c8819128eb9db4b83d1df70ff4666e5bc9', 'ESTUDIANTE', 3, '8'),
('Prof. Carlos Mendoza',   'c.mendoza@esucar.cl', '9228105f4ea40ae4b70fde55ee2caf4495c1f188333c41ef566417ab04819f56', 'DOCENTE',    1, ''),
('Prof. Claudia Rojas',    'c.rojas@esucar.cl',   '9228105f4ea40ae4b70fde55ee2caf4495c1f188333c41ef566417ab04819f56', 'DOCENTE',    1, '')
ON CONFLICT (correo) DO NOTHING;

-- Avance inicial de muestra para alumnos de 2do y 3er semestre
INSERT INTO public.progreso (correo_alumno, material_id, asignatura_id) VALUES
('c.soto@esucar.cl', 'base_701', 7),
('c.soto@esucar.cl', 'base_702', 7),
('c.soto@esucar.cl', 'base_801', 8),
('d.morales@esucar.cl', 'base_1301', 13),
('d.morales@esucar.cl', 'base_1302', 13),
('d.morales@esucar.cl', 'base_1401', 14),
('d.morales@esucar.cl', 'base_1501', 15),
('d.morales@esucar.cl', 'base_801',  8)
ON CONFLICT (correo_alumno, material_id) DO NOTHING;

-- Consultas iniciales de muestra
INSERT INTO public.mensajes (correo_alumno, nombre_alumno, asignatura_nombre, asunto, mensaje, respuesta, estado, fecha)
SELECT 'd.morales@esucar.cl', 'Sargento Diego Morales', 'Derecho Administrativo Policial',
       'Unidad 1: Plazos de sumario', 'Profesor, ¿cuál es el plazo reglamentario de instrucción en el reglamento vigente?',
       'El plazo ordinario es de 20 días hábiles, prorrogable previa resolución fundada. Revise la página 14 de la Guía U1.',
       'RESPONDIDA', '28/11/2026'
WHERE NOT EXISTS (SELECT 1 FROM public.mensajes);

INSERT INTO public.mensajes (correo_alumno, nombre_alumno, asignatura_nombre, asunto, mensaje, respuesta, estado, fecha)
SELECT 'c.soto@esucar.cl', 'Cabo Camila Soto', 'Derechos Humanos Aplicados a la Función',
       'Unidad 2: Protocolo de intervención', 'Profesora, ¿el caso práctico de la Unidad 2 se entrega en formato PDF o presencial?',
       '', 'PENDIENTE', '29/11/2026'
WHERE (SELECT COUNT(*) FROM public.mensajes) = 1;
