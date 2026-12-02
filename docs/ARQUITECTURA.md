# Arquitectura y Análisis Algorítmico

## 1. Diagrama de Clases (Resumen por Paquetes)

```mermaid
classDiagram
    class Identificable {
        <<interface>>
        +getClave() String
    }
    class Entidad {
        <<abstract>>
        -boolean activo
        +isActivo() boolean
        +setActivo(boolean)
    }
    Identificable <|.. Entidad

    class Cliente
    class Vehiculo
    class Marca
    class Modelo
    class Proveedor
    class Usuario
    class ItemCatalogo {
        <<abstract>>
        -String codigo
        -String nombre
        -double precio
    }
    class Repuesto {
        -int stock
        -int stockMinimo
        -Repuesto[] alternativos
    }
    class Servicio
    class OrdenTrabajo
    class Factura
    class Compra
    class RegistroAuditoria

    Entidad <|-- Cliente
    Entidad <|-- Vehiculo
    Entidad <|-- Marca
    Entidad <|-- Modelo
    Entidad <|-- Proveedor
    Entidad <|-- Usuario
    Entidad <|-- ItemCatalogo
    ItemCatalogo <|-- Repuesto
    ItemCatalogo <|-- Servicio
    Identificable <|.. OrdenTrabajo
    Identificable <|.. Factura
    Identificable <|.. Compra
    Identificable <|.. RegistroAuditoria

    class GestorArreglo~T~ {
        <<abstract>>
        -T[] datos
        -TablaHash~T~ indice
        +agregar(T)
        +leerCualquiera(String) T
        +listarOrdenados(Comparator) T[]
        +existe(Predicate) boolean
    }
    class TablaHash~V~
    class ColaPrioridad~T~
    class Ordenador {
        +mergeSort(T[], Comparator) T[]
        +quickSort(T[], Comparator) T[]
        +busquedaBinaria(T[], T, Comparator) int
    }
    GestorArreglo --> TablaHash
    GestorArreglo --> Ordenador

    class Taller {
        -GestorUsuarios usuarios
        -GestorClientes clientes
        -GestorVehiculos vehiculos
        -Catalogo catalogo
        -GestorOrdenes ordenes
        -HistorialFacturas facturas
        -GestorCompras compras
        -GestorAuditoria auditoria
    }

    class Persistencia {
        <<interface>>
        +cargar(Taller)
        +guardar(Taller)
    }
    class GestorBD
    class GestorArchivos
    Persistencia <|.. GestorBD
    Persistencia <|.. GestorArchivos
```

## 2. Diagrama Entidad-Relación (SQLite - `datos/taller.db`)

```mermaid
erDiagram
    usuarios ||--o{ ordenes : atiende
    clientes ||--o{ vehiculos : posee
    clientes ||--o{ ordenes : solicita
    marcas ||--o{ modelos : agrupa
    modelos ||--o{ vehiculos : define
    modelos ||--o{ catalogo : compatible_con
    proveedores ||--o{ catalogo : abastece
    proveedores ||--o{ compras : vende
    catalogo ||--o{ compras : incluye
    catalogo ||--o{ orden_items : referencia
    catalogo ||--o{ repuesto_alternativos : equivale_a
    vehiculos ||--o{ ordenes : ingresa
    ordenes ||--o{ orden_items : contiene
    ordenes ||--|| facturas : genera
```

## 3. Tabla de Complejidad Algorítmica

| Operación / Estructura | Implementación | Complejidad Temporal | Complejidad Espacial |
|---|---|---|---|
| Buscar por clave (`GestorArreglo.leerCualquiera`) | `TablaHash` propia (encadenamiento separado) | O(1) promedio, O(n) peor caso | O(n) |
| Insertar `n` registros (`GestorArreglo.agregar`) | Arreglo dinámico + `TablaHash` | O(n) amortizado | O(n) |
| Verificar existencia (`GestorArreglo.existe`) | Recorrido con corte temprano | O(n) peor caso, O(1) mejor caso | O(1) |
| Generar código correlativo (`siguienteCodigo`) | Contador en memoria por prefijo | O(1) tras primera llamada | O(k) prefijos |
| Ordenar tablas y reportes (`Ordenador.mergeSort`) | MergeSort propio (estable) | O(n log n) | O(n) |
| Ranking de repuestos (`Ordenador.quickSort`) | QuickSort mediana de tres | O(n log n) promedio | O(log n) pila |
| Búsqueda en arreglo ordenado (`busquedaBinaria`) | Búsqueda binaria iterativa | O(log n) | O(1) |
| Cola de espera de órdenes (`ColaPrioridad`) | Min-Heap binario | O(log n) insertar/extraer, O(1) ver mínimo | O(n) |
| Buscar repuestos alternativos (`Catalogo.buscarAlternativas`) | Grafo no dirigido + BFS (búsqueda en anchura) | O(V + E) | O(V) |
| Persistencia (`GestorBD.guardar`) | Transacción SQLite única | O(total registros) | O(1) adicional |
