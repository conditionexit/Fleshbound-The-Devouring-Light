package entities;
/**
 * A speed power up in the level . Picking it up makes the player move faster for a few seconds
 * @author Zarifa
 */
public class SpeedBoost {
    private final float x; // center of the power-up in the world
    private final float y;
    private boolean consumed;

    public SpeedBoost(float x, float y){
        this.x=x;
        this.y=y;
    }
    public float getX() {
        return x;
    }
    public float getY() {
        return y;
    }

    public boolean isConsumed() {
        return consumed;
    }
    public void consume(){
        consumed=true;
    }
    // Puts the power-up back in the level, used when the player dies.
    public void drop(){
        consumed = false;
    }
}
