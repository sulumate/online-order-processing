MAIN_SOURCES := $(shell find src/main/java -name '*.java' | sort)
TEST_SOURCES := $(shell find src/test/java -name '*.java' | sort)

.PHONY: build run test clean

build:
	mkdir -p out/main
	javac --release 17 -Xlint:all -Werror -d out/main $(MAIN_SOURCES)

run: build
	java -cp out/main kz.aitu.orders.Main

test: build
	mkdir -p out/test
	javac --release 17 -Xlint:all -Werror -cp out/main -d out/test $(TEST_SOURCES)
	java -cp out/main:out/test kz.aitu.orders.OrderFacadeTest

clean:
	rm -rf out
