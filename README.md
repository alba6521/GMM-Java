# GMM-Java
Aplicación desarrollada en **Java 21** para la asignatura de **Programación de Servicios y Procesos (PSP)** del ciclo de Desarrollo de Aplicaciones Multiplataforma (DAM).
El proyecto reúne diferentes funcionalidades relacionadas con la gestión de procesos, concurrencia, comunicación entre procesos y planificación de CPU.

## 🚀 Funcionalidades

El proyecto está dividido en los siguientes módulos:

1. **Monitor de entorno:** consulta información del sistema operativo, JVM y recursos disponibles.
2. **Ejecución de procesos:** permite configurar y ejecutar comandos externos.
3. **Control de procesos:** supervisa PID, tiempos de ejecución, códigos de salida y estados.
4. **Gestión de entrada y salida:** captura STDOUT y STDERR, redirige flujos y genera logs.
5. **Procesamiento paralelo:** realiza recuentos de vocales mediante tareas concurrentes y compara los resultados con una ejecución secuencial.
6. **Análisis de Bernstein:** identifica dependencias RAW, WAR y WAW entre tareas.
7. **Planificación de CPU:** simula los algoritmos FCFS, SJF, SRTF, Round Robin y Prioridades.
8. **Consulta de registros:** permite revisar el historial de ejecuciones.

## 🛠️ Tecnologías utilizadas

- Intellij

## 📁 Estructura del proyecto

```text
GMM-Java/
│
├── pom.xml
│
├── src/
│   ├── main/
│   │   └── java/
│   │       └── es/ilerna/psp/gmm/
│   │           ├── Main.java
│   │           ├── ui/
│   │           ├── entorno/
│   │           ├── procesos/
│   │           ├── comunicacion/
│   │           ├── worker/
│   │           ├── bernstein/
│   │           ├── planificacion/
│   │           └── util/
│   │
│   └── test/
│       └── java/
│
├── datos/
├── evidencias/
├── logs/
└── resultados/
```




