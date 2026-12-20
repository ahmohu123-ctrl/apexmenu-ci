package apexprobe;

/** Plain class on purpose: the bridge finds onInitializeClient reflectively. */
public class Probe {
   public void onInitializeClient() {
      System.out.println("APEX PROBE: entrypoint ran inside the running game");
   }
}
