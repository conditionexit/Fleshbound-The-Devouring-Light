package entities;
/**
 * a saw blade that hurts the player on touch
 * @author zarifa
 */
public final class Saw{
    public final float x,y,size;
    public Saw(float x, float y, float size){
        this.x=x; this.y=y; this.size=size;
    }
    public boolean touches(float px,float py, float pw, float ph){
        return px<x+size && px+pw>x && py<y+size && py+ph>y;
    }
}
