package name.buycycle.vendor.ebest.message;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ResMessageCharacterizationTest {

  private static final String RES =
      "HEAD\n"
          + ".Func,Sample Desc,tr=t1;\n"
          + "BEGIN_DATA_MAP\n"
          + "t1InBlock,In,input;\n"
          + "begin\n"
          + "code, shcode, shcode, char, 6;\n"
          + "short,row,row,char;\n"
          + "end\n"
          + "t1OutBlock,Out,output,occurs\n"
          + "begin\n"
          + "name, hname, hname, char, 20;\n"
          + "price, price, price, long, 8;\n"
          + "end\n"
          + "END_DATA_MAP\n";

  private static Path dir() throws Exception {
    Path base = Paths.get("target", "characterization-tmp");
    Files.createDirectories(base);
    return Files.createTempDirectory(base, "res");
  }

  private static ResFileData parse(String content) throws Exception {
    Path d = dir();
    Path f = d.resolve("t1.res");
    Files.write(f, content.getBytes(StandardCharsets.US_ASCII));
    return new ResFileReader().load(f.toFile());
  }

  @Test
  void readerParsesFileIntoBlocks() throws Exception {
    ResFileData data = parse(RES);
    assertEquals("t1", data.getName());
    assertEquals(".Func", data.getResType());
    assertEquals("SampleDesc", data.getDescription());
    assertEquals(Arrays.asList("t1InBlock", "t1OutBlock_repeat"),
        new ArrayList<>(data.getDataMap().keySet()));
    List<Map<String, String>> in = data.getDataBlock("t1InBlock");
    assertEquals(1, in.size());
    assertEquals("[COLUMN=shcode, DESC=code, TYPE=char, SIZE=6]",
        in.get(0).entrySet().toString().replace(", ", "|").replace("|", ", ")
            .replace("[", "[").replace("]", "]").replaceAll("\\s+", " "));
    assertEquals(Arrays.asList("shcode"), data.getRequestColumnList());
    assertEquals("t1InBlock", data.getRequestBlockName());
    assertEquals(Arrays.asList("t1OutBlock_repeat"), Arrays.asList(data.getResponseBlockName()));
    Map<String, List<String>> cols = data.getResponseColumnMap();
    assertEquals(Arrays.asList("hname", "price"), cols.get("t1OutBlock_repeat"));
    assertEquals(1, cols.size());
  }

  @Test
  void readerByNameRequiresRootPath() {
    ResFileReader reader = new ResFileReader();
    assertNull(reader.getResRootPath());
    MessageException e = assertThrows(MessageException.class, () -> reader.load("t1"));
    assertEquals("res root path is null.", e.getMessage());
  }

  @Test
  void readerByNameUsesRootPath() throws Exception {
    Path d = dir();
    Files.write(d.resolve("t1.res"), RES.getBytes(StandardCharsets.US_ASCII));
    ResFileReader reader = new ResFileReader();
    reader.setResRootPath(d.toString());
    assertEquals(d.toString(), reader.getResRootPath());
    assertEquals("t1", reader.load("t1").getName());
  }

  @Test
  void readerMissingFileThrows() throws Exception {
    Path d = dir();
    assertThrows(java.io.FileNotFoundException.class,
        () -> new ResFileReader().load(new File(d.toFile(), "none.res")));
  }

  @Test
  void readerMissingEndThrows() throws Exception {
    MessageException e = assertThrows(MessageException.class,
        () -> parse("HEAD\n.Func,d\nBEGIN_DATA_MAP\nt1InBlock,In\nbegin\na,b,c,d,e\n"));
    assertEquals("not found END character : [end]", e.getMessage());
  }

  @Test
  void dataGetters() {
    ResFileData d = new ResFileData("n");
    assertEquals("n", d.getName());
    assertNull(d.getResType());
    assertNull(d.getDescription());
    d.setResType(ResFileData.REAL);
    d.setDescription("x");
    assertEquals(".Feed", d.getResType());
    assertEquals("x", d.getDescription());
    assertNull(d.getDataBlock("zz"));
    d.setDataBlock("aInBlock", Collections.<Map<String, String>>emptyList());
    assertEquals(Collections.emptyList(), d.getRequestColumnList());
    assertEquals(0, d.getResponseBlockName().length);
    assertEquals(0, d.getResponseColumnMap().size());
  }

  @Test
  void requestBlockNameWithoutInBlockThrows() {
    ResFileData d = new ResFileData("n");
    assertThrows(IndexOutOfBoundsException.class, d::getRequestBlockName);
  }

  @Test
  void repositoryRoutesByType() throws Exception {
    ResDataRepository repo = new ResDataRepository();
    ResFileData q = new ResFileData("q");
    q.setResType(ResFileData.QUERY);
    ResFileData r = new ResFileData("r");
    r.setResType(ResFileData.REAL);
    repo.putResFileData("q", q);
    repo.putResFileData("r", r);
    assertSame(q, repo.getResFileData("q"));
    assertSame(r, repo.getResFileData("r"));
    assertNull(repo.getResFileData("none"));
    assertSame(q, repo.getResMap(ResFileData.QUERY).get("q"));
    assertSame(r, repo.getResMap(ResFileData.REAL).get("r"));
    assertNull(repo.getResMap("other"));
  }

  @Test
  void repositoryRejectsInvalidType() {
    ResDataRepository repo = new ResDataRepository();
    ResFileData bad = new ResFileData("b");
    bad.setResType(".Other");
    MessageException e = assertThrows(MessageException.class, () -> repo.putResFileData("b", bad));
    assertEquals("invalid res type", e.getMessage());
    assertThrows(NullPointerException.class,
        () -> repo.putResFileData("c", new ResFileData("c")));
  }
}
