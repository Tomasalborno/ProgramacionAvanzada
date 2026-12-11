package com.ecommerce.ui;

import com.ecommerce.exception.DatosInvalidosException;
import com.ecommerce.exception.EcommerceException;
import com.ecommerce.model.Categoria;
import com.ecommerce.model.Rol;
import com.ecommerce.model.Usuario;

/** Carga datos de ejemplo (categorías, productos de los tres tipos y un usuario por rol) para probar el sistema. */
public final class DatosDemo {

    private DatosDemo() { }

    public static String cargar(Servicios s, Usuario admin) throws EcommerceException {
        if (!s.categorias.listar(admin).isEmpty() || !s.productos.listarCatalogo(admin).isEmpty()) {
            return "Ya hay categorías o productos cargados: no se agregó nada.";
        }
        Categoria tec = s.categorias.alta(admin, "Tecnología", "Computación, periféricos y accesorios");
        Categoria hogar = s.categorias.alta(admin, "Hogar", "Muebles y artículos para el hogar");
        Categoria cursos = s.categorias.alta(admin, "Cursos online", "Formación y capacitación digital");

        s.productos.crearFisico(admin, "TEC-001", "Teclado mecánico", "Teclado 60% con switches rojos", 45000, tec.getId(), 20, 0.8, "30x10x4 cm");
        s.productos.crearFisico(admin, "TEC-002", "Monitor 24 pulgadas", "Monitor Full HD 75Hz", 180000, tec.getId(), 5, 3.5, "55x35x20 cm");
        s.productos.crearImportado(admin, "TEC-003", "Mouse gamer inalámbrico", "Mouse 16000 DPI", 25000, tec.getId(), 15, 0.2, "China", 35);
        s.productos.crearImportado(admin, "TEC-004", "Auriculares bluetooth", "Auriculares con cancelación de ruido (sin stock a propósito)", 60000, tec.getId(), 0, 0.3, "Vietnam", 35);
        s.productos.crearFisico(admin, "HOG-001", "Silla ergonómica", "Silla de oficina con apoyo lumbar", 120000, hogar.getId(), 8, 12, "60x60x120 cm");
        s.productos.crearDigital(admin, "CUR-001", "Curso de Java desde cero", "20 horas de video", 12000, cursos.getId(), "https://cursos.ejemplo.com/java", 850);

        StringBuilder resumen = new StringBuilder("Datos de demostración cargados: 3 categorías y 6 productos.\n");
        resumen.append(registrar(s, admin, "Cliente", "Demo", "cliente@demo.com", "cliente123", Rol.CLIENTE));
        resumen.append(registrar(s, admin, "Operador", "Demo", "operador@demo.com", "operador123", Rol.OPERADOR_VENTAS));
        resumen.append(registrar(s, admin, "Logística", "Demo", "logistica@demo.com", "logistica123", Rol.RESPONSABLE_LOGISTICA));
        return resumen.toString().trim();
    }

    private static String registrar(Servicios s, Usuario admin, String nombre, String apellido, String email,
                                    String password, Rol rol) throws EcommerceException {
        try {
            s.usuarios.registrar(admin, nombre, apellido, email, password, rol);
            return "  " + rol + ": " + email + " / " + password + "\n";
        } catch (DatosInvalidosException e) {
            return "  " + rol + ": " + email + " ya existía (no se modificó)\n";
        }
    }
}
