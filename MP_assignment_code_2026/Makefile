
SRC_DIR = src/

SRC_FILES = $(wildcard ${SRC_DIR}*/*.java)
OBJ_FILES := $(SRC_FILES:.java=.class)

$(SRC_DIR)%.class: $(SRC_DIR)%.java
	javac $<


all: ${OBJ_FILES}

clean:
	rm -r ${OBJ_FILES} src/**/*.class