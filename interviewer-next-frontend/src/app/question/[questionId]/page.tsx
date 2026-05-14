"use server";
import { getQuestionVoByIdUsingGet } from "@/api/questionController";
import QuestionCard from "@/components/QuestionCard";
import "./index.css";

/**
 * 题目详情页
 * @constructor
 */
export default async function QuestionPage(props: {
  params: Promise<{ questionId: string }>;
}) {
  const params = await props.params;
  const { questionId } = params;

  // 获取题目详情
  let question: API.QuestionVO | undefined = undefined;
  try {
    const res = await getQuestionVoByIdUsingGet({
      id: Number(questionId),
    });
    question = res.data;
  } catch (e: any) {
    console.error("获取题目详情失败，" + e.message);
  }
  // 错误处理
  if (!question) {
    return <div>获取题目详情失败，请刷新重试</div>;
  }

  return (
    <div id="questionPage">
      <QuestionCard question={question} />
    </div>
  );
}
