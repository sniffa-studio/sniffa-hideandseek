package studio.sniffa.hideandseek.client.render

import net.minecraft.world.phys.Vec3
import org.joml.Vector3f

object CameraSpace {

    fun offset(x: Double, y: Double, z: Double, camera: Vec3): Vector3f =
        Vector3f((x - camera.x).toFloat(), (y - camera.y).toFloat(), (z - camera.z).toFloat())

    fun offset(at: Vec3, camera: Vec3): Vector3f = offset(at.x, at.y, at.z, camera)
}
