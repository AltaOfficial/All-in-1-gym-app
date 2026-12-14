import { View, Text, ScrollView, FlatList, StyleSheet } from "react-native";
import { memo, useCallback, useEffect, useMemo, useRef, useState } from "react";
import { format } from "date-fns";
import {
  ExerciseLogType,
  ExerciseType,
  WorkoutLogType,
  WorkoutType,
} from "../types/ExerciseTypes";
import { getWorkoutHistory } from "../services/getWorkoutHistory";
import { EffortEnum } from "../types/effortEnum";

// Every width and height is a whole number, and every cell draws only its
// right and bottom border inside its own box. That keeps the header, the
// sub-header and the data columns exactly the same width, so they cannot
// drift apart however many workouts are logged.
const LEFT_WIDTH = 100;
const SUB_WIDTHS = [38, 38, 38, 74, 122]; // R, W, E, Rest, Notes
const COL_WIDTH = SUB_WIDTHS.reduce((a, b) => a + b, 0); // 310
const HEADER_ROW_HEIGHT = 30;
const EXERCISE_ROW_HEIGHT = 60;
const SET_ROW_HEIGHT = 40;
const SUB_HEADERS = ["R", "W", "E", "Rest", "Notes"];

const effortColor = (effortType?: EffortEnum | null) => {
  switch (effortType) {
    case EffortEnum.FAILED:
      return "#F43A45";
    case EffortEnum.MAX_EFFORT:
      return "#ea580c";
    case EffortEnum.HARD:
      return "#f97316";
    case EffortEnum.MEDIUM:
      return "#eab308";
    case EffortEnum.EASY:
      return "#22c55e";
    default:
      return "#141414";
  }
};

const getItemLayout = (_: unknown, index: number) => ({
  length: COL_WIDTH,
  offset: COL_WIDTH * index,
  index,
});

const Cell = ({
  text,
  width,
  height,
  bg,
  align = "center",
  small,
}: {
  text: string;
  width: number;
  height: number;
  bg?: string;
  align?: "center" | "left";
  small?: boolean;
}) => (
  <View
    style={[
      styles.cell,
      { width, height, backgroundColor: bg },
      align === "left" && styles.cellLeft,
    ]}
  >
    <Text
      style={[styles.text, small && styles.small, align === "left" && styles.textLeft]}
      numberOfLines={2}
    >
      {text}
    </Text>
  </View>
);

const HeaderColumn = memo(({ log }: { log: WorkoutLogType }) => (
  <View style={{ width: COL_WIDTH }}>
    <Cell
      text={format(new Date(log.date), "MM/dd/yyyy")}
      width={COL_WIDTH}
      height={HEADER_ROW_HEIGHT}
    />
    <View style={styles.row}>
      {SUB_HEADERS.map((label, i) => (
        <Cell key={label} text={label} width={SUB_WIDTHS[i]} height={HEADER_ROW_HEIGHT} />
      ))}
    </View>
  </View>
));

const DataColumn = memo(
  ({
    log,
    exercises,
  }: {
    log: WorkoutLogType;
    exercises: ExerciseType[];
  }) => {
    // One pass over the log instead of a .find() for every single set.
    const byExercise = useMemo(() => {
      const map = new Map<string, ExerciseLogType>();
      for (const exerciseLog of log.exerciseLogs ?? []) {
        map.set(exerciseLog.exerciseParentId, exerciseLog);
      }
      return map;
    }, [log]);

    return (
      <View style={{ width: COL_WIDTH }}>
        {exercises.map((exercise, exerciseIndex) => {
          const exerciseLog = exercise.id ? byExercise.get(exercise.id) : undefined;
          return (
            <View key={exercise.id ?? exerciseIndex}>
              <View style={[styles.cell, { width: COL_WIDTH, height: EXERCISE_ROW_HEIGHT }]} />
              {Array.from({ length: exercise.goalSets ?? 0 }, (_, setIndex) => {
                const set = exerciseLog?.setsList?.[setIndex];
                const weightBased = !!exercise.isWeightBased;
                const bg = weightBased ? effortColor(set?.effortType) : "black";
                return (
                  <View key={setIndex} style={styles.row}>
                    <Cell
                      small
                      bg={bg}
                      width={SUB_WIDTHS[0]}
                      height={SET_ROW_HEIGHT}
                      text={weightBased ? set?.repsDone?.toString() ?? "" : ""}
                    />
                    <Cell
                      small
                      bg={bg}
                      width={SUB_WIDTHS[1]}
                      height={SET_ROW_HEIGHT}
                      text={
                        !weightBased || set?.weight == 0
                          ? ""
                          : set?.weight?.toString() ?? ""
                      }
                    />
                    <Cell
                      small
                      bg={bg}
                      width={SUB_WIDTHS[2]}
                      height={SET_ROW_HEIGHT}
                      text={weightBased ? set?.effortType?.toString()[0] ?? "" : ""}
                    />
                    <Cell
                      small
                      bg="black"
                      width={SUB_WIDTHS[3]}
                      height={SET_ROW_HEIGHT}
                      text={set?.restTimeInSeconds ? set.restTimeInSeconds + "s" : ""}
                    />
                    <Cell
                      small
                      bg="black"
                      width={SUB_WIDTHS[4]}
                      height={SET_ROW_HEIGHT}
                      text=""
                    />
                  </View>
                );
              })}
            </View>
          );
        })}
      </View>
    );
  }
);

const WorkoutHistoryTable = ({ workout }: { workout?: WorkoutType }) => {
  const [workoutLogData, setWorkoutLogData] = useState<WorkoutLogType[]>([]);
  const headerListRef = useRef<FlatList<WorkoutLogType>>(null);
  const dataListRef = useRef<FlatList<WorkoutLogType>>(null);
  const scrollSource = useRef<"header" | "data" | null>(null);
  const shouldScrollToEnd = useRef(false);
  const workoutId = workout?.id;
  const exercises = useMemo(() => workout?.exercises ?? [], [workout?.exercises]);

  useEffect(() => {
    if (!workoutId) {
      setWorkoutLogData([]);
      return;
    }
    // Ignore a slow response for a workout the user has already switched away from.
    let cancelled = false;
    setWorkoutLogData([]);
    getWorkoutHistory(workoutId).then((data) => {
      if (cancelled) return;
      shouldScrollToEnd.current = true;
      setWorkoutLogData(data);
    });
    return () => {
      cancelled = true;
    };
  }, [workoutId]);

  // Show the most recent workouts first, once the columns have been measured.
  const handleContentSizeChange = useCallback(() => {
    if (!shouldScrollToEnd.current) return;
    shouldScrollToEnd.current = false;
    headerListRef.current?.scrollToEnd({ animated: false });
    dataListRef.current?.scrollToEnd({ animated: false });
  }, []);

  const handleHeaderScroll = (event: any) => {
    if (scrollSource.current === "data") return;
    scrollSource.current = "header";
    dataListRef.current?.scrollToOffset({
      offset: event.nativeEvent.contentOffset.x,
      animated: false,
    });
    requestAnimationFrame(() => {
      scrollSource.current = null;
    });
  };

  const handleDataScroll = (event: any) => {
    if (scrollSource.current === "header") return;
    scrollSource.current = "data";
    headerListRef.current?.scrollToOffset({
      offset: event.nativeEvent.contentOffset.x,
      animated: false,
    });
    requestAnimationFrame(() => {
      scrollSource.current = null;
    });
  };

  const renderHeader = useCallback(
    ({ item }: { item: WorkoutLogType }) => <HeaderColumn log={item} />,
    []
  );
  const renderData = useCallback(
    ({ item }: { item: WorkoutLogType }) => <DataColumn log={item} exercises={exercises} />,
    [exercises]
  );
  const keyExtractor = useCallback(
    (item: WorkoutLogType, index: number) => item.id ?? String(index),
    []
  );

  const listProps = {
    data: workoutLogData,
    horizontal: true,
    keyExtractor,
    getItemLayout,
    scrollEventThrottle: 16,
    showsHorizontalScrollIndicator: false,
    initialNumToRender: 3,
    maxToRenderPerBatch: 3,
    windowSize: 5,
    onContentSizeChange: handleContentSizeChange,
  } as const;

  return (
    <View className="flex-1" style={styles.table}>
      {/* Fixed top headers */}
      <View style={styles.row}>
        <View style={{ width: LEFT_WIDTH }}>
          <Cell text="Date" width={LEFT_WIDTH} height={HEADER_ROW_HEIGHT} />
          <Cell text="Workouts" width={LEFT_WIDTH} height={HEADER_ROW_HEIGHT} />
        </View>
        <FlatList
          {...listProps}
          ref={headerListRef}
          renderItem={renderHeader}
          onScroll={handleHeaderScroll}
          style={{ flex: 1 }}
        />
      </View>

      {/* Vertically scrolling body */}
      <ScrollView className="flex-1">
        <View style={styles.row}>
          {/* Fixed left column */}
          <View style={{ width: LEFT_WIDTH }}>
            {exercises.map((exercise, index) => (
              <View key={exercise.id ?? index}>
                <Cell
                  align="left"
                  text={exercise.exerciseName}
                  width={LEFT_WIDTH}
                  height={EXERCISE_ROW_HEIGHT}
                />
                {Array.from({ length: exercise.goalSets ?? 0 }, (_, setIndex) => (
                  <Cell
                    key={setIndex}
                    align="left"
                    small
                    width={LEFT_WIDTH}
                    height={SET_ROW_HEIGHT}
                    text={`Set ${setIndex + 1}: ${
                      exercise.time ? exercise.time + "s" : exercise.goalReps + " reps"
                    }`}
                  />
                ))}
              </View>
            ))}
          </View>

          {/* Horizontally scrolling, virtualized data columns */}
          <FlatList
            {...listProps}
            ref={dataListRef}
            renderItem={renderData}
            extraData={exercises}
            onScroll={handleDataScroll}
            style={{ flex: 1 }}
          />
        </View>
      </ScrollView>
    </View>
  );
};

const styles = StyleSheet.create({
  table: {
    borderTopWidth: 1,
    borderLeftWidth: 1,
    borderColor: "white",
  },
  row: {
    flexDirection: "row",
  },
  cell: {
    justifyContent: "center",
    alignItems: "center",
    borderRightWidth: 1,
    borderBottomWidth: 1,
    borderColor: "white",
  },
  cellLeft: {
    alignItems: "flex-start",
    paddingLeft: 5,
  },
  text: {
    color: "white",
    textAlign: "center",
  },
  textLeft: {
    textAlign: "left",
  },
  small: {
    fontSize: 12,
  },
});

export default WorkoutHistoryTable;
