#!/usr/bin/env python3
"""Builds the Samsung TV package from the same channels and radio stations as the Android app.

The .wgt is not signed: Samsung only accepts a certificate tied to the owner's TV, so signing
happens on the owner's computer (see tizen/INSTALLAZIONE.md).
"""
import json, re, struct, sys, zipfile, zlib
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
APP=ROOT/"tizen/app"
STATIONS=ROOT/"app/src/main/java/com/mourad/radiomaroc/StationRepository.java"

def stations():
    text=STATIONS.read_text(encoding="utf-8")
    result=[]
    for block in re.findall(r"new Station\((.*?)\)(?=,\s*new Station|\s*\)\);)",text,re.S):
        block=re.sub(r'ART \+ "[^"]*"','null',block)
        block=re.sub(r"\bCAT_\w+",lambda m:'"'+re.search(m.group(0)+r' = "([^"]*)"',text).group(1)+'"',block)
        id,name,city,category,description,url,second,third,logo,_=json.loads("["+block+"]")
        result.append({"id":"radio-"+id,"radio":True,"name":name,"city":city,"category":category,"description":description,
            "stream":url,"sources":[u for u in (url,second,third) if u],"logo":logo})
    assert len(result)==text.count("new Station("),"A radio station was not understood"
    return result

def icon(size=512):
    """Same drawing as the Android icon: a television with a play symbol."""
    dark,green=(11,17,25),(181,242,120)
    def color(x,y):
        if 47<=x<=66 and abs(y-53)<=11*(66-x)/19:return green
        if 29<=x<79 and 36<=y<70:return dark
        if 22<=x<86 and 29<=y<77 or 38<=x<70 and 82<=y<86:return green
        return dark
    rows=b"".join(b"\0"+b"".join(bytes(color(x*108/size,y*108/size)) for x in range(size)) for y in range(size))
    chunk=lambda kind,data:struct.pack(">I",len(data))+kind+data+struct.pack(">I",zlib.crc32(kind+data))
    return b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",size,size,8,2,0,0,0))+chunk(b"IDAT",zlib.compress(rows,9))+chunk(b"IEND",b"")

def main(target):
    version=re.search(r'versionName = "([^"]+)"',(ROOT/"app/build.gradle.kts").read_text()).group(1)
    config=re.sub(r'(<widget [^>]*\bversion=")[^"]+',lambda m:m.group(1)+version,(APP/"config.xml").read_text(encoding="utf-8"))
    data={"version":version,"channels":json.loads((ROOT/"app/src/main/assets/channels.json").read_text(encoding="utf-8")),"stations":stations()}
    files={"config.xml":config.encode(),"data.js":("window.ARABIA="+json.dumps(data,ensure_ascii=False)+";\n").encode(),"icon.png":icon()}
    for name in ("index.html","style.css","app.js"):files[name]=(APP/name).read_bytes()
    folder=target/"app";folder.mkdir(parents=True,exist_ok=True)
    for name,content in files.items():(folder/name).write_bytes(content)
    package=target/f"ArabiaTV-Samsung-{version}.wgt"
    with zipfile.ZipFile(package,"w",zipfile.ZIP_DEFLATED) as archive:
        for name,content in files.items():archive.writestr(name,content)
    print(package,package.stat().st_size,"bytes,",len(data["channels"]),"channels,",len(data["stations"]),"radio stations")

if __name__=="__main__":main(Path(sys.argv[1] if len(sys.argv)>1 else ROOT/"tizen/build"))
