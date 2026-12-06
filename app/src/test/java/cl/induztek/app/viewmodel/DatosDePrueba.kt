package cl.induztek.app.viewmodel

import cl.induztek.app.model.CodigoRol
import cl.induztek.app.model.Usuario
import cl.induztek.app.network.RolDto

object DatosDePrueba {

    fun usuario(
        id: Long = 1,
        rol: CodigoRol = CodigoRol.JEFE_TECNICO,
        nombre: String = "Jefe Técnico",
        correo: String = "jefe@induztek.cl",
        activo: Boolean = true,
        debeCambiarContrasena: Boolean = false
    ) = Usuario(
        idUsuario = id, idRol = rol.id, codigoRol = rol, rut = "11111111-1", nombre = nombre,
        correo = correo, passwordHash = "", activo = activo, debeCambiarContrasena = debeCambiarContrasena
    )

    val jefe = usuario()
    val tecnico = usuario(id = 3, rol = CodigoRol.TECNICO, nombre = "Diego Soto", correo = "diego.soto@induztek.ejemplo")
    val cliente = usuario(id = 7, rol = CodigoRol.CLIENTE, nombre = "Envasadora del Pacífico", correo = "mfuentes@envpacifico.ejemplo")

    val rolTecnico = RolDto(1, "TECNICO", "Técnico")
    val rolCliente = RolDto(4, "CLIENTE", "Cliente")
}
