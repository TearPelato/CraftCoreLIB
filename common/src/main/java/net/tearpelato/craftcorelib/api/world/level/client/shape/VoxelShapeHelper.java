package net.tearpelato.craftcorelib.api.world.level.client.shape;

import com.google.common.base.Preconditions;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

public class VoxelShapeHelper
{
    public static VoxelShape combineAll(Collection<VoxelShape> shapes)
    {
        return shapes.stream().reduce(Shapes.empty(), VoxelShapeHelper::join).optimize();
    }

    public static VoxelShape combine(List<VoxelShape> shapes)
    {
        return combineAll(shapes);
    }

    public static VoxelShape setMaxHeight(VoxelShape source, double height)
    {
        return mapBoxes(source, box -> Shapes.box(box.minX, box.minY, box.minZ, box.maxX, height, box.maxZ));
    }

    public static VoxelShape limitHorizontal(VoxelShape source)
    {
        return mapBoxes(source, box -> Shapes.box(
                limit(box.minX), box.minY, limit(box.minZ),
                limit(box.maxX), box.maxY, limit(box.maxZ)));
    }

    public static VoxelShape[] getRotatedShapes(VoxelShape source)
    {
        return new VoxelShape[] {
                rotate(source, Direction.SOUTH),
                rotate(source, Direction.WEST),
                rotate(source, Direction.NORTH),
                rotate(source, Direction.EAST)
        };
    }

    public static VoxelShape rotate(VoxelShape source, Direction direction)
    {
        return createRotatedShape(source.bounds(), direction);
    }

    public static VoxelShape rotateHorizontally(VoxelShape shape, Direction direction)
    {
        Preconditions.checkArgument(direction.getAxis().isHorizontal());
        return mapBoxes(shape, box -> createRotatedShape(box, direction));
    }

    public static VoxelShape rotateShape(VoxelShape source, Direction direction)
    {
        Direction target = direction.getAxis().isHorizontal() ? direction.getClockWise() : Direction.EAST;
        return mapBoxes(source, box -> createRotatedShape(box, target));
    }

    public static Vec3 rotateVec3(Vec3 vec, Direction dir)
    {
        return switch (dir)
        {
            case SOUTH -> new Vec3(-vec.x, vec.y, -vec.z);
            case WEST -> new Vec3(vec.z, vec.y, -vec.x);
            case EAST -> new Vec3(-vec.z, vec.y, vec.x);
            default -> vec;
        };
    }

    private static VoxelShape mapBoxes(VoxelShape source, Function<AABB, VoxelShape> mapper)
    {
        return combineAll(source.toAabbs().stream().map(mapper).toList());
    }

    private static VoxelShape join(VoxelShape a, VoxelShape b)
    {
        return Shapes.joinUnoptimized(a, b, BooleanOp.OR);
    }

    private static VoxelShape createRotatedShape(AABB box, Direction direction)
    {
        return switch (direction)
        {
            case WEST -> Shapes.box(1 - box.maxX, box.minY, 1 - box.maxZ, 1 - box.minX, box.maxY, 1 - box.minZ);
            case NORTH -> Shapes.box(box.minZ, box.minY, 1 - box.maxX, box.maxZ, box.maxY, 1 - box.minX);
            case SOUTH -> Shapes.box(1 - box.maxZ, box.minY, box.minX, 1 - box.minZ, box.maxY, box.maxX);
            default -> Shapes.box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
        };
    }

    private static double limit(double value)
    {
        return Mth.clamp(value, 0.0, 1.0);
    }
}