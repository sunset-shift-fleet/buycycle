package name.buycycle.vendor.ebest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import name.buycycle.control.rvo.ResTable;
import name.buycycle.control.rvo.TableHeader;
import name.buycycle.service.ebest.vo.ResDesc;
import name.buycycle.service.ebest.vo.TableHeaderItem;
import name.buycycle.vendor.ebest.config.vo.Connect;
import name.buycycle.vendor.ebest.config.vo.User;
import name.buycycle.vendor.ebest.event.vo.req.Request;
import name.buycycle.vendor.ebest.event.vo.req.RequestBody;
import name.buycycle.vendor.ebest.event.vo.req.RequestHeader;
import name.buycycle.vendor.ebest.event.vo.res.Response;
import name.buycycle.vendor.ebest.event.xaobject.XAObjectException;
import name.buycycle.vendor.ebest.exception.ConnectFailException;
import name.buycycle.vendor.ebest.exception.RequestTimeOutException;
import name.buycycle.vendor.ebest.message.MessageException;
import name.buycycle.vendor.ebest.session.com4j.XA_MESSAGE_ID;
import name.buycycle.vendor.ebest.session.com4j.XA_SERVER_TYPE;
import org.junit.jupiter.api.Test;

class ValueObjectCharacterizationTest {

  private static Request request(String tr, String key, String value) {
    RequestBody body = new RequestBody();
    body.setTrName(tr);
    Map<String, String> q = new LinkedHashMap<>();
    q.put(key, value);
    body.setQuery(q);
    Request r = new Request();
    r.setBody(body);
    return r;
  }

  @Test
  void requestEqualsComparesTrNameAndFirstValueOnly() {
    assertEquals(request("t1", "a", "1"), request("t1", "b", "1"));
    assertNotEquals(request("t1", "a", "1"), request("t2", "a", "1"));
    assertNotEquals(request("t1", "a", "1"), request("t1", "a", "2"));
    assertNotEquals(null, request("t1", "a", "1"));
    assertNotEquals("x", request("t1", "a", "1"));
    assertEquals(request("t1", "a", "1").hashCode(), request("t1", "z", "1").hashCode());
    assertEquals("1", request("t1", "a", "1").getFirstValue());
  }

  @Test
  void requestEqualsWithMultipleQueryEntriesIsFalse() {
    Request multi = request("t1", "a", "1");
    multi.getBody().getQuery().put("b", "2");
    assertFalse(multi.equals(request("t1", "a", "1")));
    assertFalse(request("t1", "a", "1").equals(multi));
  }

  @Test
  void requestEqualsWithEmptyTargetQueryThrows() {
    Request empty = request("t1", "a", "1");
    empty.getBody().setQuery(Collections.<String, String>emptyMap());
    assertThrows(java.util.NoSuchElementException.class,
        () -> request("t1", "a", "1").equals(empty));
  }

  @Test
  void requestHeaderGeneratesUuidWhenMissing() {
    RequestHeader h = new RequestHeader();
    String first = h.getUuid();
    assertEquals(36, first.length());
    assertEquals(first, h.getUuid());
    h.setUuid("fixed");
    assertEquals("fixed", h.getUuid());
    h.setUuid("");
    assertEquals(36, h.getUuid().length());
  }

  @Test
  void requestAccessorsAndBodyDefaults() {
    Request r = new Request();
    RequestHeader h = new RequestHeader();
    r.setHeader(h);
    assertSame(h, r.getHeader());
    RequestBody b = new RequestBody();
    assertFalse(b.isbNext());
    b.setbNext(true);
    assertTrue(b.isbNext());
    assertNull(b.getTrName());
    assertNull(b.getQuery());
  }

  @Test
  void responseCollectsHeaderAndBodyRowsInOrder() {
    Response res = new Response("u1");
    assertEquals("u1", res.getHeader("uuid"));
    res.putHeader("k", "v");
    assertEquals("[uuid, k]", res.getHeader().keySet().toString());
    Map<String, String> row1 = new LinkedHashMap<>();
    row1.put("a", "1");
    Map<String, String> row2 = new LinkedHashMap<>();
    row2.put("a", "2");
    res.putBody("blk", row1);
    res.putBody("blk", row2);
    assertEquals(2, res.getBody().get("blk").size());
    assertSame(row2, res.getBody().get("blk").get(1));
    assertNull(new Response().getHeader("uuid"));
    assertTrue(new Response().getHeader().containsKey("uuid"));
  }

  @Test
  void resTableAccumulatesHeadersAndItems() {
    ResTable t = new ResTable();
    assertTrue(t.getHeaders().isEmpty());
    TableHeader th = new TableHeader("Name", "name");
    t.setHeaders(th);
    assertSame(th, t.getHeaders().get(0));
    assertEquals("start", th.getAlign());
    assertFalse(th.isSortable());
    assertEquals("Name", th.getText());
    assertEquals("name", th.getValue());
    th.setAlign("end");
    th.setSortable(true);
    th.setText("T");
    th.setValue("v");
    assertEquals("end", th.getAlign());
    assertTrue(th.isSortable());
    TableHeaderItem item = new TableHeaderItem();
    item.setName("n");
    item.setDesc("d");
    t.setItems(item);
    assertEquals(1, t.getItems().size());
    assertEquals("d", t.getItems().get(0).getDesc());
    t.setItems(Collections.<TableHeaderItem>emptyList());
    assertTrue(t.getItems().isEmpty());
    t.setHeaders(Collections.<TableHeader>emptyList());
    assertTrue(t.getHeaders().isEmpty());
  }

  @Test
  void resDescHoldsMap() {
    Map<String, java.util.List<Map<String, String>>> m = new LinkedHashMap<>();
    ResDesc d = new ResDesc(m);
    assertSame(m, d.getResDescMap());
    d.setResDescMap(null);
    assertNull(d.getResDescMap());
  }

  @Test
  void configBeansRoundTrip() {
    Connect c = new Connect();
    c.setSzServerIP("h");
    c.setnServerPort(1);
    c.setConnectTimeOut(2);
    c.setRequestReadTimeOut(3);
    assertEquals("h", c.getSzServerIP());
    assertEquals(1, c.getnServerPort());
    assertEquals(2, c.getConnectTimeOut());
    assertEquals(3, c.getRequestReadTimeOut());
    User u = new User();
    u.setId("i");
    u.setPw("p");
    u.setCpwd("c");
    assertEquals("i", u.getId());
    assertEquals("p", u.getPw());
    assertEquals("c", u.getCpwd());
  }

  @Test
  void exceptionsAndEnums() {
    assertEquals("해당서버에 연결할 수 없습니다.", new ConnectFailException().getMessage());
    assertEquals("요청 경과시간이 초과 되었습니다. timeOut = 5", new RequestTimeOutException(5).getMessage());
    assertEquals("m", new MessageException("m").getMessage());
    assertEquals("x", new XAObjectException("x").getMessage());
    assertEquals(-1, XA_MESSAGE_ID.XA_FAILED.comEnumValue());
    assertEquals(0, XA_MESSAGE_ID.XA_SUCCESS.comEnumValue());
    assertEquals(-1, XA_SERVER_TYPE.XA_NOSELECTED_SERVER.comEnumValue());
    assertEquals(0, XA_SERVER_TYPE.XA_REAL_SERVER.comEnumValue());
    assertEquals(1, XA_SERVER_TYPE.XA_SIMUL_SERVER.comEnumValue());
  }
}
