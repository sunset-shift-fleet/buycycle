package name.buycycle.vendor.ebest.manage.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import name.buycycle.configuration.ebest.vo.EBestConfig;
import name.buycycle.vendor.ebest.event.vo.req.Request;
import name.buycycle.vendor.ebest.event.xaobject.vo.XAObject;
import org.junit.jupiter.api.Test;

class CommandCharacterizationTest {

  @Test
  void subscribeCommandFluentSettersAndToString() {
    XARealSubscribeCommand cmd = new XARealSubscribeCommand("START");
    Request req = new Request();
    EBestConfig cfg = new EBestConfig();
    assertNull(cmd.getRequest());
    assertNull(cmd.getEBestConfig());
    assertNull(cmd.getXaRealResponseEvent());
    assertSame(cmd, cmd.setRequest(req));
    assertSame(cmd, cmd.setEBestConfig(cfg));
    assertSame(cmd, cmd.setXaRealResponseEvent(null));
    assertSame(req, cmd.getRequest());
    assertSame(cfg, cmd.getEBestConfig());
    assertEquals("START", cmd.getCommand());
    assertEquals("START", cmd.toString());
    cmd.setCommand("STOP");
    assertEquals("STOP", cmd.toString());
  }

  @Test
  void blockingCommandPutThenTake() {
    BlockingCommand bc = new BlockingCommand();
    bc.put("hello");
    String v = bc.take();
    assertEquals("hello", v);
  }

  @Test
  void blockingCommandTakeTimesOutWithTimeOutCommand() {
    BlockingCommand bc = new BlockingCommand(10);
    assertSame(bc, bc.setTimeOutCommand("TIMEOUT"));
    String v = bc.take();
    assertEquals("TIMEOUT", v);
  }

  @Test
  void blockingCommandHandsOverBetweenThreads() throws Exception {
    BlockingCommand bc = new BlockingCommand();
    Thread t = new Thread(() -> bc.put("x"));
    t.start();
    String v = bc.take();
    t.join();
    assertEquals("x", v);
  }

  @Test
  void xaObjectHolds() {
    XAObject o = new XAObject();
    assertNull(o.getIxaType());
    assertNull(o.getEventCookie());
    o.setEventCookie(null);
    assertNull(o.getEventCookie());
  }
}
