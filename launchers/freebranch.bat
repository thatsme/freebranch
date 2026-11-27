@echo off
java -Xmx256M -Djava.security.manager=allow -Xss8M -cp lib\freebranch.jar;lib\commons-lang-2.0.jar;lib\forms-1.0.5.jar;lib\jibx\jibx-run.jar;lib\jibx\xpp3.jar;lib\bindings.jar;lib\xalan.jar;lib\serializer.jar;lib\xml-apis.jar;lib\xercesImpl.jar;lib\jortho.jar;lib\flatlaf-3.8.jar;lib\flatlaf-extras-3.8.jar;lib\jsvg-2.2.0.jar freebranch.main.FreeMindStarter
