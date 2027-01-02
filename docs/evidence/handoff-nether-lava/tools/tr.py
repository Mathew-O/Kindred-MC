import sys
for a in 'abc':
    p=f'/home/user/t87{a}/companion-server-adapter/src/gametest/java/dev/kindred/fabric/ReplayGameTests.java'; s=open(p).read(); k='                        KindredMod.LOGGER.info("TRIAL: the enderman put at'
    assert s.count(k)==1
    s=s.replace(k,'''                        var hit = world.raycast(new net.minecraft.world.RaycastContext(body.getEyePos(), mob.getEyePos(), net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE, body));
                        KindredMod.LOGGER.info("TRIAL: from {} to {} hits {} {} {}", body.getEyePos().subtract(Vec3d.of(boxOrigin)), mob.getEyePos().subtract(Vec3d.of(boxOrigin)), hit.getType(), hit.getBlockPos().subtract(boxOrigin), world.getBlockState(hit.getBlockPos()));
'''+k); open(p,'w').write(s)
