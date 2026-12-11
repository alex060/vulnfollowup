# Decálogo de desarrollo de software sostenible - BORRADOR

1. **Paginar y filtrar en el servidor:** no enviar 10 000 filas si la pantalla muestra 20.
2. **Cachear lo que no cambia** (listas de proveedores, catálogos) en el cliente.
3. **Comprimir las respuestas** JSON grandes y no enviar campos que nadie usa.
4. **Tareas pesadas en segundo plano** con cola acotada, para no mantener hilos y conexiones bloqueados.
5. **Consultas con índices** y sin bucles de consultas (evitar el problema N+1).
6. **Desactivar el registro detallado** (`show-sql`) fuera de desarrollo.
7. **Imágenes y contenedores pequeños:** imágenes base ligeras y compilación en varias etapas.
8. **Apagar lo que no se usa:** entornos de pruebas y demos que no corren 24 h.
9. **Código mantenible y con pruebas:** menos regresiones, menos repetición de trabajo y de ejecuciones.
10. **Medir antes y después** de optimizar, y documentarlo para poder repetirlo.
