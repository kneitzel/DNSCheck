import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { expect, it } from "vitest";
import { RecordTypeSelect } from "./components/ZoneViewPanel";

it("offers zone types and displays the IANA name for a numeric DNS type", () => {
  const html = renderToStaticMarkup(createElement(RecordTypeSelect, {
    value: "TYPE261",
    onChange: () => {},
  }));
  expect(html).toContain("<select");
  expect(html).toContain('<option value="A">A</option>');
  expect(html).toContain('<option value="HTTPS">HTTPS</option>');
  expect(html).toContain('<option value="TYPE261" selected="">RESINFO</option>');
  expect(html).not.toMatch(/<option value="(SOA|ANY|AXFR|OPT|TSIG)"/);
});
